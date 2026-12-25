package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.base.BaseUtils;
import lsfusion.base.ReflectionUtils;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.ControllerExceptionClientAction;
import lsfusion.interop.action.ServerResponse;
import lsfusion.interop.form.UpdateMode;
import lsfusion.interop.form.event.ChangeSelection;
import lsfusion.interop.form.property.Compare;
import lsfusion.interop.form.property.EventSource;
import lsfusion.interop.form.remote.BatchRequest;
import lsfusion.server.base.controller.remote.RemoteRequestObject;
import lsfusion.server.base.controller.thread.ExecutorFactory;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.action.controller.context.ExecutionEnvironment;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.changed.FormChanges;
import lsfusion.server.logics.form.interactive.controller.remote.RemoteForm;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.filter.RegularFilterGroupInstance;
import lsfusion.server.logics.form.interactive.instance.object.GroupObjectInstance;
import lsfusion.server.logics.form.interactive.instance.object.ObjectInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyDrawInstance;
import lsfusion.server.logics.form.interactive.listener.RemoteFormListener;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.rmi.RemoteException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

// requests of the client of the form the action runs in, sent as a client sends them - to a remote object of the form,
// which the form of a test, having no client, is given here: the first list as one batch and, unless NULL, the second as
// one that comes while the first is being made. A list is of requests divided by `;`, each a word and its arguments, by
// their names in the form:
//   filterGroup <group> <number> - the filter of a filter group, from 1, 0 for none
//   filter <property> <number>   - the user filters of the property's group: the property is greater than the number
//   order <property>             - the user orders of the property's group: by the property, descending
//   view <property> <number>     - the view filters of the property's group, as filter
//   row <group> <number>         - a row of the group made current, by its place, from 1, in what the form has read
//   select <group> <number>      - ... and the rows from the current one to it selected
//   selectAll <group>            - all the rows of the group selected
//   manual <group>               - the group updated by hand from now on
//   update <group>               - ... and updated so
//   run <action>                 - an action, for the current rows
//   runForAll <action> <number>  - ... for every row of its group, called at the row of that place
public class SendBatchAction extends InternalAction {

    private static final RemoteFormListener NO_LISTENER = new RemoteFormListener() {
        public void formCreated(RemoteForm form) {
        }

        public void formClosed(RemoteForm form) {
        }

        public void executeNotificationAction(ExecutionEnvironment env, ExecutionStack stack, String notification) {
        }

        public Set<Thread> getAllContextThreads() {
            return null;
        }
    };

    public SendBatchAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        FormInstance form = context.getFormInstance(false, true);
        String second = (String) getParam(1, context);
        try {
            RemoteForm<FormInstance> remoteForm = new RemoteForm<>(form, context.getRmiManager().getPort(), NO_LISTENER, context.stack);
            try {
                List<BatchRequest> requests = getRequests(form, (String) getParam(0, context));
                if (second == null)
                    send(remoteForm, 0, requests);
                else
                    sendTogether(remoteForm, requests, getRequests(form, second), context);
            } finally {
                remoteForm.deactivate();
            }
        } catch (Exception e) {
            throw Throwables.propagate(e);
        }
    }

    private static Void send(RemoteForm<FormInstance> remoteForm, long index, List<BatchRequest> requests) throws RemoteException {
        for (ClientAction action : remoteForm.executeBatch(index, -1, requests).actions)
            if (action instanceof ControllerExceptionClientAction)
                throw new RuntimeException("refused: " + ((ControllerExceptionClientAction) action).message);
        return null;
    }

    // a form makes its requests in the order of their indices, so the second one, sent first, waits for the first
    private static void sendTogether(RemoteForm<FormInstance> remoteForm, List<BatchRequest> first, List<BatchRequest> second, ExecutionContext<ClassPropertyInterface> context) throws Exception {
        Map<?, ?> invocations = (Map<?, ?>) ReflectionUtils.getPrivateFieldValue(RemoteRequestObject.class, remoteForm, "currentInvocations");
        ExecutorService thread = ExecutorFactory.createNewThreadService((ExecutionContext) context, 1, false);
        try {
            Future<Void> secondSent = thread.submit(() -> send(remoteForm, 1, second));
            for (long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(30); invocations.isEmpty(); Thread.sleep(10))
                if (secondSent.isDone() || System.nanoTime() > end)
                    throw new RuntimeException("the second request did not come to wait for the first");
            send(remoteForm, 0, first);
            secondSent.get(1, TimeUnit.MINUTES);
        } finally {
            thread.shutdownNow();
        }
    }

    private static List<BatchRequest> getRequests(FormInstance form, String text) throws IOException {
        List<BatchRequest> requests = new ArrayList<>();
        for (String request : text.split(";"))
            requests.add(getRequest(form, request.trim().split(" ")));
        return requests;
    }

    private static BatchRequest getRequest(FormInstance form, String[] words) throws IOException {
        int number = words.length > 2 ? Integer.parseInt(words[2]) : 0;
        switch (words[0]) {
            case "filterGroup":
                for (RegularFilterGroupInstance filterGroup : form.regularFilterGroups)
                    if (filterGroup.entity.getSID().equals(words[1]))
                        return new BatchRequest.SetRegularFilter(filterGroup.getID(), number > 0 ? filterGroup.filters.get(number - 1).getID() : -1);
                throw new RuntimeException("no filter group " + words[1]);
            case "filter":
                return new BatchRequest.SetUserFilters(Collections.singletonMap(form.getPropertyDraw(words[1]).toDraw.getID(), getFilters(form, words[1], number)));
            case "view":
                return new BatchRequest.SetViewFilters(form.getPropertyDraw(words[1]).toDraw.getID(), getFilters(form, words[1], number), null);
            case "order":
                return new BatchRequest.SetPropertyOrders(Collections.singletonMap(form.getPropertyDraw(words[1]).toDraw.getID(),
                        Collections.singletonList(new BatchRequest.SetPropertyOrders.PropertyOrder(form.getPropertyDraw(words[1]).getID(), getKey(MapFact.EMPTY()), false))));
            case "row":
            case "select":
                GroupObjectInstance group = form.getGroupObjectInstance(words[1]);
                return new BatchRequest.ChangeGroupObject(group.getID(), getKey(group.keys.getKey(number - 1)), words[0].equals("select") ? ChangeSelection.MOVEEND : null);
            case "selectAll":
                return new BatchRequest.SelectAll(form.getGroupObjectInstance(words[1]).getID(), new int[0], new byte[0][], new boolean[0]);
            case "manual":
            case "update":
                return new BatchRequest.ChangeMode(form.getGroupObjectInstance(words[1]).getID(), false, null, null, 0, null, null, false,
                        words[0].equals("manual") ? UpdateMode.MANUAL : UpdateMode.FORCE, null);
            case "run":
            case "runForAll":
                PropertyDrawInstance<?> action = form.getPropertyDraw(words[1]);
                return new BatchRequest.ExecuteEventAction(words[0].equals("run") ? ServerResponse.CHANGE : ServerResponse.GROUP_CHANGE, new int[]{action.getID()},
                        new byte[][]{getKey(number > 0 ? action.toDraw.keys.getKey(number - 1) : action.toDraw != null ? action.toDraw.getGroupObjectValue() : MapFact.EMPTY())}, new EventSource[]{EventSource.EDIT}, new byte[][]{null});
            default:
                throw new RuntimeException("no request " + words[0]);
        }
    }

    // as a client sends a condition (UserFilterInstance.deserialize)
    private static byte[][] getFilters(FormInstance form, String property, int value) throws IOException {
        ByteArrayOutputStream filter = new ByteArrayOutputStream();
        DataOutputStream filterStream = new DataOutputStream(filter);
        filterStream.writeInt(form.getPropertyDraw(property).getID());
        filterStream.writeBoolean(false); // no column
        filterStream.writeBoolean(false); // not negated
        Compare.GREATER.serialize(filterStream);
        BaseUtils.serializeObject(filterStream, value);
        filterStream.writeBoolean(true);
        return new byte[][]{filter.toByteArray()};
    }

    private static byte[] getKey(ImMap<ObjectInstance, ? extends ObjectValue> objects) throws IOException {
        ByteArrayOutputStream key = new ByteArrayOutputStream();
        FormChanges.serializeGroupObjectValue(new DataOutputStream(key), objects);
        return key.toByteArray();
    }
}

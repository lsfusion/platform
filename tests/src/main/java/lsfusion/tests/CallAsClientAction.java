package lsfusion.tests;

import com.google.common.base.Throwables;
import lsfusion.base.BaseUtils;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImSet;
import lsfusion.base.lambda.EConsumer;
import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.ControllerExceptionClientAction;
import lsfusion.interop.action.ServerResponse;
import lsfusion.interop.form.object.table.grid.user.toolbar.StatisticsType;
import lsfusion.interop.form.property.Compare;
import lsfusion.interop.form.property.EventSource;
import lsfusion.interop.form.property.PropertyGroupType;
import lsfusion.interop.form.property.cell.UserInputResult;
import lsfusion.interop.form.remote.BatchRequest;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.language.ScriptingErrorLog;
import lsfusion.server.language.ScriptingLogicsModule;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.form.interactive.changed.FormChanges;
import lsfusion.server.logics.form.interactive.controller.remote.RemoteForm;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.object.GroupObjectInstance;
import lsfusion.server.logics.form.interactive.instance.object.ObjectInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyDrawInstance;
import lsfusion.server.logics.form.interactive.listener.RemoteFormListener;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.physics.dev.integration.internal.to.InternalAction;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

// a call of the client of the open form the action runs in, sent as a client sends it: to a remote object of the form, what
// it names and gives in bytes. The calls are told at siRequest (ShowIfCalls.lsf). The form of a test has no client, so the
// remote object is made for the call. One the form refuses fails the action, with what the client is told
public class CallAsClientAction extends InternalAction {

    private static final RemoteFormListener NO_LISTENER = (RemoteFormListener) Proxy.newProxyInstance(RemoteFormListener.class.getClassLoader(),
            new Class[]{RemoteFormListener.class}, (proxy, method, args) -> null);

    public CallAsClientAction(ScriptingLogicsModule LM, ValueClass... classes) {
        super(LM, classes);
    }

    @Override
    public void executeInternal(ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException {
        try {
            RemoteForm<FormInstance> remoteForm = new RemoteForm<>(context.getFormInstance(false, true), context.getRmiManager().getPort(), NO_LISTENER, context.stack);
            try {
                call(remoteForm, context);
            } finally {
                remoteForm.deactivate();
            }
        } catch (IOException | ScriptingErrorLog.SemanticErrorException e) {
            throw Throwables.propagate(e);
        }
    }

    private void call(RemoteForm<FormInstance> remoteForm, ExecutionContext<ClassPropertyInterface> context) throws IOException, SQLException, SQLHandledException, ScriptingErrorLog.SemanticErrorException {
        String call = (String) getParam(0, context), value = (String) getParam(3, context);
        String[] conditions = ((String) getParam(1, context)).split(","), names = String.join(",", conditions).replace("|", "").split(",");
        PropertyDrawInstance<?> property = remoteForm.form.getPropertyDraw(names[0]);
        int groupID = property.toDraw.getID(), propertyID = property.getID();
        List<byte[]> keys = getKeys(property, context);
        byte[] key = keys.get(0);

        String answer = null;
        switch (call) {
            case "change":
            case "group change":
                byte[] input = getBytes(push -> { // as AsyncInput.deserializePush reads it
                    push.writeByte(3);
                    BaseUtils.writeObject(push, UserInputResult.singleValue(value));
                });
                checkRefused(remoteForm.executeBatch(0, -1, Collections.singletonList(new BatchRequest.ExecuteEventAction(call.equals("change") ? ServerResponse.CHANGE : ServerResponse.GROUP_CHANGE,
                        new int[]{propertyID}, new byte[][]{key}, new EventSource[]{EventSource.EDIT}, new byte[][]{input}))));
                break;
            case "paste":
                checkRefused(remoteForm.pasteMulticellValue(0, -1, Collections.singletonMap(propertyID, keys),
                        Collections.singletonMap(propertyID, BaseUtils.serializeObject(value)), Collections.singletonMap(propertyID, value)));
                break;
            case "paste table": // of two rows
                List<Integer> propertyIDs = new ArrayList<>();
                List<byte[]> cells = new ArrayList<>();
                ArrayList<String> texts = new ArrayList<>();
                for (String name : names) {
                    String cell = propertyIDs.isEmpty() ? value : value + " into " + name;
                    propertyIDs.add(remoteForm.form.getPropertyDraw(name).getID());
                    cells.add(BaseUtils.serializeObject(cell));
                    texts.add(cell);
                }
                checkRefused(remoteForm.pasteExternalTable(0, -1, new ArrayList<>(propertyIDs), Collections.nCopies(names.length, key),
                        Collections.nCopies(2, cells), new ArrayList<>(Collections.nCopies(2, texts)), false));
                break;
            case "statistics":
                answer = remoteForm.getStatistics(0, -1, groupID, StatisticsType.ALL, propertyID, key).mostFrequent.toString();
                break;
            case "group":
                answer = getText(remoteForm.groupData(0, -1, Collections.singletonMap(propertyID, keys), Collections.emptyMap(), Collections.emptyMap(), false));
                break;
            case "copy": // of the rows marked
                remoteForm.executeBatch(0, -1, Collections.singletonList(new BatchRequest.SelectAll(groupID, new int[0], new byte[0][], new boolean[0])));
                answer = remoteForm.copyExternalTable(1, 0, Collections.nCopies(keys.size(), propertyID), keys).second.toString();
                break;
            case "lookup":
            case "optimistic lookup":
            case "values":
            case "optimistic values":
                answer = getText(remoteForm.getAsyncValues(call.startsWith("optimistic") ? -1 : 0, -1, propertyID, key,
                        call.endsWith("values") ? ServerResponse.VALUES : ServerResponse.CHANGE, "", 0, 0));
                break;
            case "input lookup":
                answer = getText(remoteForm.getAsyncValues(-1, -1, propertyID, getBytes(out -> out.writeInt(0)), ServerResponse.INPUT, "", 0, 0));
                break;
            case "order":
            case "filter":
            case "view filter":
            case "pivot":
                GroupObjectInstance group = property.toDraw;
                List<Integer> listed = new ArrayList<>();
                for (String name : names)
                    listed.add(remoteForm.form.getPropertyDraw(name).getID());
                BatchRequest request;
                if (call.equals("order"))
                    request = new BatchRequest.SetPropertyOrders(Collections.singletonMap(groupID, listed.stream().map(id -> new BatchRequest.SetPropertyOrders.PropertyOrder(id, key, true)).collect(Collectors.toList())));
                else if (call.equals("pivot"))
                    request = new BatchRequest.ChangeMode(groupID, true, listed.stream().mapToInt(id -> id).toArray(), Collections.nCopies(names.length, key).toArray(new byte[0][]),
                            names.length, PropertyGroupType.SUM, null, false, null, null);
                else {
                    byte[][] filters = IntStream.range(0, names.length).mapToObj(i -> getBytes(filter -> { // as RemoteForm.deserializeUserFilters reads it
                        filter.writeInt(listed.get(i));
                        filter.writeBoolean(true);
                        filter.write(key);
                        filter.writeBoolean(false);
                        Compare.EQUALS.serialize(filter);
                        BaseUtils.serializeObject(filter, value);
                        filter.writeBoolean(!conditions[i].endsWith("|"));
                    })).toArray(byte[][]::new);
                    request = call.equals("filter") ? new BatchRequest.SetUserFilters(Collections.singletonMap(groupID, filters)) : new BatchRequest.SetViewFilters(groupID, filters, null);
                }
                checkRefused(remoteForm.executeBatch(0, -1, Collections.singletonList(request)));
                if (call.equals("order"))
                    answer = getNames(group.getUserOrders().keyOrderSet(), column -> column.property.getSID());
                else if (call.equals("filter"))
                    answer = getNames(group.getUserFilters(), filter -> filter.column.property.getSID() + (filter.junction ? "" : "|"));
                else if (call.equals("pivot"))
                    answer = Stream.of(getNames(group.setGroupMode.groupProps, column -> column.property.getSID()).split(",")).sorted().collect(Collectors.joining(","));
                else
                    answer = String.valueOf(group.getDynamicFilters(GroupObjectInstance.DynamicFilters.ALL).size());
                break;
            default:
                throw new UnsupportedOperationException(call);
        }
        findProperty("siAnswer[]").change(answer, context);
    }

    private static <T> String getNames(Iterable<T> listed, Function<T, String> name) {
        List<String> names = new ArrayList<>();
        for (T entry : listed)
            names.add(name.apply(entry));
        return names.isEmpty() ? "nothing" : String.join(",", names);
    }

    private static void checkRefused(ServerResponse response) {
        for (ClientAction action : response.actions)
            if (action instanceof ControllerExceptionClientAction)
                throw new RuntimeException("refused: " + ((ControllerExceptionClientAction) action).message);
    }

    // the keys the call names its objects by - of the columns of the property or, where it has none, of its rows; one of no
    // object where it names none
    private List<byte[]> getKeys(PropertyDrawInstance<?> property, ExecutionContext<ClassPropertyInterface> context) throws SQLException, SQLHandledException, ScriptingErrorLog.SemanticErrorException {
        ImSet<GroupObjectInstance> columnGroups = property.getColumnGroupObjects();
        ObjectInstance object = (columnGroups.isEmpty() ? property.toDraw : columnGroups.single()).getOrderObjects().get(0);
        List<byte[]> keys = new ArrayList<>();
        for (ObjectValue named : new ObjectValue[]{getParamValue(2, context), findProperty("siAlso[]").readClasses(context)})
            if (!named.isNull())
                keys.add(getKey(MapFact.singleton(object, named)));
        Double number = (Double) findProperty("siNumber[]").read(context);
        if (number != null) // a web client gives a number made of its double
            keys.add(getBytes(key -> {
                key.writeInt(1);
                key.writeInt(object.getID());
                BaseUtils.serializeObject(key, BigDecimal.valueOf(number));
            }));
        return keys.isEmpty() ? Collections.singletonList(getKey(MapFact.EMPTY())) : keys;
    }

    private static byte[] getKey(ImMap<ObjectInstance, ? extends ObjectValue> objects) {
        return getBytes(key -> FormChanges.serializeGroupObjectValue(key, objects));
    }

    private static byte[] getBytes(EConsumer<DataOutputStream, IOException> write) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            write.accept(new DataOutputStream(bytes));
        } catch (IOException e) {
            throw Throwables.propagate(e);
        }
        return bytes.toByteArray();
    }

    // what can be read in an answer's bytes, null for no answer
    private static String getText(byte[] bytes) {
        return bytes != null ? new String(bytes, StandardCharsets.ISO_8859_1).replaceAll("[^ -~]", "") : null;
    }
}

package lsfusion.server.logics.form.interactive.controller.remote;

import com.google.common.base.Throwables;
import lsfusion.base.BaseUtils;
import lsfusion.base.Pair;
import lsfusion.base.Result;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.MapFact;
import lsfusion.base.col.SetFact;
import lsfusion.base.col.interfaces.immutable.ImList;
import lsfusion.base.col.interfaces.immutable.ImMap;
import lsfusion.base.col.interfaces.immutable.ImOrderMap;
import lsfusion.base.col.interfaces.mutable.*;
import lsfusion.base.col.interfaces.mutable.mapvalue.ImFilterValueMap;
import lsfusion.base.col.interfaces.mutable.mapvalue.ImValueMap;
import lsfusion.base.file.FileData;
import lsfusion.base.file.RawFileData;
import lsfusion.interop.action.*;
import lsfusion.interop.base.exception.RemoteMessageException;
import lsfusion.interop.form.FormClientData;
import lsfusion.interop.form.event.FormEvent;
import lsfusion.interop.form.object.table.grid.user.design.FormUserPreferences;
import lsfusion.interop.form.object.table.grid.user.design.GroupObjectUserPreferences;
import lsfusion.interop.form.object.table.grid.user.toolbar.ColumnStatistics;
import lsfusion.interop.form.object.table.grid.user.toolbar.FormGrouping;
import lsfusion.interop.form.object.table.grid.user.toolbar.StatisticsType;
import lsfusion.interop.form.print.FormPrintType;
import lsfusion.interop.form.print.ReportGenerationData;
import lsfusion.interop.form.property.EventSource;
import lsfusion.interop.form.remote.BatchRequest;
import lsfusion.interop.form.remote.RemoteFormInterface;
import lsfusion.server.base.caches.IdentityLazy;
import lsfusion.server.base.controller.context.AbstractContext;
import lsfusion.server.base.controller.context.Context;
import lsfusion.server.base.controller.remote.RemoteRequestObject;
import lsfusion.server.base.controller.stack.ParamMessage;
import lsfusion.server.base.controller.stack.StackMessage;
import lsfusion.server.base.controller.stack.ThisMessage;
import lsfusion.server.base.controller.thread.SyncType;
import lsfusion.server.base.controller.thread.ThreadLocalContext;
import lsfusion.server.base.controller.thread.ThreadUtils;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.type.Type;
import lsfusion.server.data.value.DataObject;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.language.EvalScriptingLogicsModule;
import lsfusion.server.logics.action.controller.stack.EExecutionStackCallable;
import lsfusion.server.logics.action.controller.stack.EvalExecutionStack;
import lsfusion.server.logics.action.controller.stack.ExecutionStack;
import lsfusion.server.logics.action.session.DataSession;
import lsfusion.server.logics.classes.data.ParseException;
import lsfusion.server.logics.form.interactive.action.async.AsyncEventExec;
import lsfusion.server.logics.form.interactive.action.async.PushAsyncAdd;
import lsfusion.server.logics.form.interactive.action.async.PushAsyncResult;
import lsfusion.server.logics.form.interactive.action.async.PushExternalInput;
import lsfusion.server.logics.form.interactive.action.input.InputResult;
import lsfusion.server.logics.form.interactive.changed.FormChanges;
import lsfusion.server.logics.form.interactive.controller.context.RemoteFormContext;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.FormInstanceContext;
import lsfusion.server.logics.form.interactive.controller.remote.serialization.ServerSerializationPool;
import lsfusion.server.logics.form.interactive.design.ComponentView;
import lsfusion.server.logics.form.interactive.design.ContainerView;
import lsfusion.server.logics.form.interactive.design.FormView;
import lsfusion.server.logics.form.interactive.event.FormServerEvent;
import lsfusion.server.logics.form.interactive.event.UserEventObject;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.InteractiveFormReportManager;
import lsfusion.server.logics.form.interactive.instance.filter.FilterInstance;
import lsfusion.server.logics.form.interactive.instance.filter.RegularFilterGroupInstance;
import lsfusion.server.logics.form.interactive.instance.filter.UserFilterInstance;
import lsfusion.server.logics.form.interactive.instance.object.PropertyColumn;
import lsfusion.server.logics.form.interactive.instance.object.GroupMode;
import lsfusion.server.logics.form.interactive.instance.object.GroupObjectInstance;
import lsfusion.server.logics.form.interactive.instance.object.ObjectInstance;
import lsfusion.server.logics.form.interactive.instance.property.PropertyDrawInstance;
import lsfusion.server.logics.form.interactive.listener.RemoteFormListener;
import lsfusion.server.logics.form.interactive.property.Async;
import lsfusion.server.logics.form.open.stat.PrintAction;
import lsfusion.server.logics.form.stat.FormDataManager;
import lsfusion.server.logics.form.stat.FormSelectTop;
import lsfusion.server.logics.form.stat.struct.FormIntegrationType;
import lsfusion.server.logics.form.stat.struct.export.StaticExportData;
import lsfusion.server.logics.form.stat.struct.export.plain.csv.ExportCSVAction;
import lsfusion.server.logics.form.stat.print.tree.TreeReportGenerator;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.object.GroupObjectEntity;
import lsfusion.server.logics.form.struct.property.PropertyDrawEntity;
import lsfusion.server.logics.navigator.controller.remote.RemoteNavigator;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.admin.log.ServerLoggers;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.log4j.Logger;
import org.jetbrains.annotations.NotNull;
import org.json.JSONArray;
import org.json.JSONObject;

// form controller exec/eval/change (ParseException / IOException already imported above / via java.io.*)
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.ControllerResultClientAction;
import lsfusion.interop.action.ControllerExceptionClientAction;
import lsfusion.base.file.RawFileData;
import lsfusion.base.file.FileData;
import lsfusion.base.file.NamedFileData;
import lsfusion.server.logics.classes.data.file.FileClass;
import lsfusion.server.logics.classes.data.file.HumanReadableFileClass;
import lsfusion.server.logics.classes.data.StringClass;
import java.nio.charset.StandardCharsets;
import lsfusion.server.logics.BusinessLogics;
import lsfusion.server.language.action.LA;
import lsfusion.server.language.property.LP;
import lsfusion.server.language.property.oraction.LAP;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.controller.context.ExecutionEnvironment;
import lsfusion.server.logics.classes.ValueClass;
import lsfusion.server.logics.property.classes.infer.ClassType;
import lsfusion.server.logics.property.data.SessionDataProperty;
import lsfusion.server.physics.dev.id.name.CompoundNameUtils;
import lsfusion.server.data.type.TypeSerializer;
import lsfusion.server.physics.admin.authentication.controller.remote.RemoteConnection;
import lsfusion.server.physics.admin.authentication.security.policy.SecurityPolicy;

import javax.swing.*;
import java.io.*;
import java.lang.ref.WeakReference;
import java.rmi.RemoteException;
import java.sql.SQLException;
import java.util.*;
import java.util.function.Function;
import java.util.function.Supplier;

import static lsfusion.base.BaseUtils.deserializeObject;

// фасад для работы с клиентом
public class RemoteForm<F extends FormInstance> extends RemoteRequestObject implements RemoteFormInterface, BatchRequest.Requests<ExecutionStack> {
    private final static Logger logger = ServerLoggers.remoteLogger;

    public final F form;
    private final FormView richDesign;

    private final WeakReference<RemoteFormListener> weakRemoteFormListener;

    @Override
    protected Context createContext() {
        return new RemoteFormContext<>(this);
    }

    public RemoteForm(F form, int port, RemoteFormListener remoteFormListener, ExecutionStack upStack) throws RemoteException {
        super(port, upStack, form.entity.getSID(), form.isSync() ? SyncType.SYNC : SyncType.NOSYNC);

        this.form = form;
        this.richDesign = form.entity.view;

        this.weakRemoteFormListener = new WeakReference<>(remoteFormListener);
        createPausablesExecutor();

        remoteFormListener.formCreated(this);
    }

    public Pair<RemoteFormInterface, String> getFormExternal(ExecutionStack stack) {
        JSONObject result = new JSONObject();
        FormInstanceContext context = getRemoteContext();
        // read in the request of the navigator that opened the form : the events of the reading are the form's code
        result.put("initial", getFormChangesExternal(new EvalExecutionStack(getCustomizeLM(), stack), context).get("modify"));
        result.put("meta", getMetaExternal().serialize());
        return new Pair<>(this, result.toString());
    }

    public RemoteFormListener getRemoteFormListener() {
        return weakRemoteFormListener.get();
    }

    public Object getTreeGroupReportData(long requestIndex, long lastReceivedRequestIndex, final int groupId, final FormUserPreferences userPreferences) throws RemoteException {
        return processRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {

            if (logger.isDebugEnabled()) {
                logger.debug(String.format("getTreeGroupReportData Action. GroupID: %s", groupId));
            }

            GroupObjectEntity groupEntity = form.entity.getGroupObject(groupId);
            if (groupEntity == null || groupEntity.treeGroup == null)
                throw new IllegalStateException("Group object " + groupId + " is not in a tree group");

            InteractiveFormReportManager formReportManager = new InteractiveFormReportManager(form, null, groupEntity.treeGroup, userPreferences);
            FormDataManager.ExportResult exportData = formReportManager.getExportData();
            RawFileData file = TreeReportGenerator.generate(groupEntity.treeGroup, exportData, form);
            return new FileData(file, FormPrintType.XLSX.getExtension());
        });
    }

    public Object getGroupReportData(long requestIndex, long lastReceivedRequestIndex, final Integer groupId, final FormUserPreferences userPreferences) throws RemoteException {
        return processRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {

            if (logger.isDebugEnabled()) {
                logger.debug(String.format("getReportData Action. GroupID: %s", groupId));
            }

            InteractiveFormReportManager formReportManager = new InteractiveFormReportManager(form, groupId, userPreferences);
            FormPrintType printType = FormPrintType.XLSX;
            ReportGenerationData reportGenerationData = formReportManager.getReportData(printType);

            int minSizeForExportToCSV = Settings.get().getMinSizeForReportExportToCSV();
            if(minSizeForExportToCSV >= 0 && reportGenerationData.reportSourceData.length > minSizeForExportToCSV) {
                FormDataManager.ExportResult exportData = formReportManager.getExportData();
                FormIntegrationType type = FormIntegrationType.CSV;
                RawFileData file = new ExportCSVAction(null, formReportManager.getFormEntity(), ListFact.EMPTY(), ListFact.EMPTY(), SetFact.EMPTYORDER(), SetFact.EMPTY(),
                        type, null, FormSelectTop.NULL(), null, false, null, false, true).exportReport(new StaticExportData(exportData.keys, exportData.properties), exportData.hierarchy);
                return new FileData(new RawFileData(ArrayUtils.addAll(new byte[]{(byte) 0xef, (byte) 0xbb, (byte) 0xbf}, file.getBytes())), type.getExtension()); //add bom bytes

            } else {
                if(!Settings.get().isGenerateReportsOnWebServer() && !form.isNative())
                    return new FileData(PrintAction.exportToFileByteArray(reportGenerationData, printType, null, null), printType.getExtension());

                return reportGenerationData;
            }
        });
    }

    /**
     * этот метод не имеет специальной обработки RMI-вызова, т.к. предполагается,
     * что он отработаывает как ImmutableMethod через createAndExecute
     */
    public byte[] getRichDesignByteArray(FormInstanceContext context) {
        //будем использовать стандартный OutputStream, чтобы кол-во передаваемых данных было бы как можно меньше
        ByteArrayOutputStream outStream = new ByteArrayOutputStream();
        try {
            new ServerSerializationPool(context).serializeObject(new DataOutputStream(outStream), richDesign);
            //            richDesign.serialize(new DataOutputStream(outStream));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        return outStream.toByteArray();
    }

    /**
     * этот метод не имеет специальной обработки RMI-вызова, т.к. предполагается, что он отработаывает как ImmutableMethod через createAndExecute
     */
    public FormUserPreferences getUserPreferences() {

        FormUserPreferences result = form.loadUserPreferences();
        
        if (logger.isDebugEnabled()) {
            logger.debug("getUserPreferences Action");
        }
        
        return result;
    }

    public ServerResponse changePageSize(long requestIndex, long lastReceivedRequestIndex, final int groupID, final Integer pageSize) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            if (logger.isDebugEnabled()) {
                GroupObjectInstance groupObject = form.getGroupObjectInstance(groupID);
                logger.debug(String.format("changePageSize: [ID: %1$d]", groupObject.getID()));
                logger.debug(String.format("new page size %s:", pageSize));
            }
            
            GroupObjectInstance groupObject = form.getGroupObjectInstance(groupID);
            form.changePageSize(groupObject, pageSize);
        });
    }

    public ServerResponse voidFormAction(long requestIndex, long lastReceivedRequestIndex) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {});
    }

    public ServerResponse gainedFocus(long requestIndex, long lastReceivedRequestIndex) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {

            if (logger.isDebugEnabled()) {
                logger.debug("gainedFocus Action");
            }
            
            form.gainedFocus(stack);
        });
    }

    public ServerResponse getRemoteChanges(long requestIndex, long lastReceivedRequestIndex, final boolean refresh, boolean forceLocalEvents) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            if (refresh) {
                form.formRefresh();
            }
            // the form's first request for its changes, which its first actions ask for (getFirstActions), ends its
            // init: what the init kept for the client runs, in the form's own request; later requests find it ended
            form.endInit();
        }, forceLocalEvents);
    }

    private static byte[] serializeAsyncs(FormInstanceContext context, Async[] asyncs) {
        try {
            ByteArrayOutputStream outStream = new ByteArrayOutputStream();
            serializeAsyncs(asyncs, context, new DataOutputStream(outStream));
            return outStream.toByteArray();
        } catch (Exception e) {
            throw Throwables.propagate(e);
        }
    }

    private static void serializeAsyncs(Async[] asyncs, FormInstanceContext context, DataOutputStream dataStream) throws IOException {
        dataStream.writeInt(asyncs.length);
        for(Async async : asyncs)
            async.serialize(context, dataStream);
    }

    private ImMap<ObjectInstance, DataObject> deserializeDataKeysValues(byte[] keysArray) throws IOException {
        return DataObject.assertDataObjects(deserializeKeysValues(keysArray));
    }
    private ImMap<ObjectInstance, ObjectValue> deserializeKeysValues(byte[] keysArray) throws IOException {
        return deserializeKeysValues(new DataInputStream(new ByteArrayInputStream(keysArray)), form);
    }
    // ... the key of a ROW a call names - the current object it changes, the row of a property's change, of a lookup -:
    // where it gives a row's objects by their values alone (88, GUnreadObject) - a row the client has not read
    // (GFormController.readRow): an object of a custom class by its id, of a built-in class by the value itself -, the
    // objects its group's list has now (FormInstance.readGroupObjectRow), read in the request that takes it, under the
    // form's lock; where the list has none, the call refused, with what says so
    private ImMap<ObjectInstance, ObjectValue> deserializeRowKeysValues(byte[] keysArray) throws IOException, SQLException, SQLHandledException {
        DataInputStream inStream = new DataInputStream(new ByteArrayInputStream(keysArray));
        MExclMap<ObjectInstance, ObjectValue> mMapValues = MapFact.mExclMap();
        MExclMap<ObjectInstance, Object> mValues = MapFact.mExclMap();
        int cnt = inStream.readInt();
        for (int i = 0 ; i < cnt; ++i) {
            ObjectInstance object = form.getObjectInstance(inStream.readInt());
            byte type = inStream.readByte();
            if (type == 88)
                mValues.exclAdd(object, BaseUtils.deserializeObject(inStream));
            else
                mMapValues.exclAdd(object, FormChanges.deserializeObjectValue(type, inStream, object.getBaseClass()));
        }
        ImMap<ObjectInstance, Object> values = mValues.immutable();
        for (GroupObjectInstance group : values.keys().group(object -> object.groupTo).keyIt()) {
            ImMap<ObjectInstance, DataObject> row = form.readGroupObjectRow(group, values);
            if (row == null)
                throw new RemoteMessageException("the call names no row of group '" + group.getSID() + "' the form shows: its list, as its filters leave it, has no such row, or the form does not show the list now");
            mMapValues.exclAddAll(row);
        }
        return mMapValues.immutable();
    }
    // ... in a request that changes - the current object, a property -: the call refused as a controller's call is
    // (ControllerExceptionClientAction), no failure of the request, which the user would be shown - null then
    private ImMap<ObjectInstance, ObjectValue> deserializeRowKeysValuesOrRefuse(byte[] keysArray) throws IOException, SQLException, SQLHandledException {
        try {
            return deserializeRowKeysValues(keysArray);
        } catch (RemoteMessageException e) {
            delayUserInteraction(new ControllerExceptionClientAction(e.getMessage(), false));
            return null;
        }
    }
    // actually in most cases there can be only DataObjects, however when getting full keys (getFullKey on client - current objects of all groups), there might be some nulls, so it's better to check this case too
    public static ImMap<ObjectInstance, ObjectValue> deserializeKeysValues(DataInputStream inStream, FormInstance form) throws IOException {
        MExclMap<ObjectInstance, ObjectValue> mMapValues = MapFact.mExclMap();
        int cnt = inStream.readInt();
        for (int i = 0 ; i < cnt; ++i) {
            ObjectInstance object = form.getObjectInstance(inStream.readInt());
            mMapValues.exclAdd(object, FormChanges.deserializeObjectValue(inStream.readByte(), inStream, object.getBaseClass()));
        }
        return mMapValues.immutable();
    }

    private static ImMap<ObjectInstance, ObjectValue> getObjectValues(DataSession session, ImMap<ObjectInstance, Object> dataKeys) throws SQLException, SQLHandledException {
        ImFilterValueMap<ObjectInstance, ObjectValue> mvKeys = dataKeys.mapFilterValues();
        for (int i=0,size=dataKeys.size();i<size;i++) {
            Object value = dataKeys.getValue(i);
            if (value != null)
                mvKeys.mapValue(i, session.getObjectValue(dataKeys.getKey(i).getBaseClass(), value));
        }
        return mvKeys.immutableValue();
    }

    @Override
    public void changeGroupObject(ExecutionStack stack, BatchRequest.ChangeGroupObject request) throws IOException, SQLException, SQLHandledException {
        GroupObjectInstance groupObject = form.getGroupObjectInstance(request.groupID);

        ImMap<ObjectInstance, ? extends ObjectValue> valueToSet = deserializeRowKeysValuesOrRefuse(request.value);
        if(valueToSet == null)
            return;

        groupObject.change(valueToSet, form, stack, request.changeSelection);

        if (logger.isDebugEnabled()) {
            logger.debug(String.format("changeGroupObject: [ID: %1$d]", groupObject.getID()));
            if (logger.isTraceEnabled()) {
                logger.trace("   keys: ");
                for (int i = 0, size = valueToSet.size(); i < size; i++) {
                    logger.trace(String.format("     %1$s == %2$s", valueToSet.getKey(i), valueToSet.getValue(i)));
                }
            }
        }
    }

    @Override
    public void expandGroupObjectRecursive(ExecutionStack stack, BatchRequest.ExpandGroupObjectRecursive request) throws SQLException, SQLHandledException {
        GroupObjectInstance group = form.getGroupObjectInstance(request.groupID);

        if (logger.isDebugEnabled())
            logger.debug(String.format("expandGroupObjectRecursive: [ID: %1$d]", group.getID()));

        group.expandCollapseAll(form, request.current, true);
    }

    @Override
    public void expandGroupObject(ExecutionStack stack, BatchRequest.ExpandGroupObject request) throws IOException, SQLException, SQLHandledException {
        GroupObjectInstance group = form.getGroupObjectInstance(request.groupID);
        ImMap<ObjectInstance, DataObject> valueToSet = deserializeDataKeysValues(request.value);
        if(valueToSet == null)
            return;

        if (logger.isDebugEnabled()) {
            GroupObjectInstance groupObject = form.getGroupObjectInstance(request.groupID);
            logger.debug(String.format("expandGroupObject: [ID: %1$d]", groupObject.getID()));
            if (logger.isTraceEnabled()) {
                logger.trace("   keys: ");
                for (int i = 0, size = valueToSet.size(); i < size; i++) {
                    logger.trace(String.format("     %1$s == %2$s", valueToSet.getKey(i), valueToSet.getValue(i)));
                }
            }
        }
        group.expandCollapseDown(form, valueToSet, true);
    }

    @Override
    public void collapseGroupObjectRecursive(ExecutionStack stack, BatchRequest.CollapseGroupObjectRecursive request) throws SQLException, SQLHandledException {
        GroupObjectInstance group = form.getGroupObjectInstance(request.groupID);

        if (logger.isDebugEnabled()) {
            GroupObjectInstance groupObject = form.getGroupObjectInstance(request.groupID);
            logger.debug(String.format("collapseGroupObjectRecursive: [ID: %1$d]", groupObject.getID()));
        }
        group.expandCollapseAll(form, request.current, false);
    }

    @Override
    public void collapseGroupObject(ExecutionStack stack, BatchRequest.CollapseGroupObject request) throws IOException, SQLException, SQLHandledException {
        GroupObjectInstance group = form.getGroupObjectInstance(request.groupID);
        ImMap<ObjectInstance, DataObject> valueToSet = deserializeDataKeysValues(request.value);
        if(valueToSet == null)
            return;

        if (logger.isDebugEnabled()) {
            GroupObjectInstance groupObject = form.getGroupObjectInstance(request.groupID);
            logger.debug(String.format("collapseGroupObject: [ID: %1$d]", groupObject.getID()));
            if (logger.isTraceEnabled()) {
                logger.trace("   keys: ");
                for (int i = 0, size = valueToSet.size(); i < size; i++) {
                    logger.trace(String.format("     %1$s == %2$s", valueToSet.getKey(i), valueToSet.getValue(i)));
                }
            }
        }
        group.collapse(form.session, valueToSet);
    }

    public ServerResponse moveGroupObject(long requestIndex, long lastReceivedRequestIndex, final int parentGroupId, final byte[] parentKey, final int childGroupId, final byte[] childKey, final int index) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            GroupObjectInstance parentGroup = form.getGroupObjectInstance(parentGroupId);
            GroupObjectInstance childGroup = form.getGroupObjectInstance(childGroupId);
            //todo:
//            form.moveGroupObject(parentGroup, deserializeGroupObjectKeys(parentGroup, parentKey));
        });
    }

    @Override
    public void scrollGroupObject(ExecutionStack stack, BatchRequest.ScrollGroupObject request) throws SQLException, SQLHandledException {
        GroupObjectInstance groupObject = form.getGroupObjectInstance(request.groupID);

        if (logger.isDebugEnabled()) {
            logger.debug(String.format("changeGroupSize: [ID: %1$d]", groupObject.getID()));
            logger.debug(String.format("new type: %s", request.scroll));
        }

        form.changeGroupObject(groupObject, request.scroll, request.changeSelection);
    }

    @Override
    public void changeMode(ExecutionStack stack, BatchRequest.ChangeMode request) throws IOException, SQLException, SQLHandledException {
        GroupObjectInstance groupObject = form.getGroupObjectInstance(request.groupObjectID);

        if (logger.isDebugEnabled()) {
            logger.debug(String.format("changeMode: [ID: %1$d]", groupObject.getID()));
        }

        if(request.setGroup) { // should correspond FormInstance constructor
            GroupMode setGroupMode = null;
            if(request.propertyIDs != null) {
                MExclSet<PropertyColumn> mGroupProps = SetFact.mExclSet(request.propertyIDs.length);
                MExclSet<PropertyColumn> mAggrProps = SetFact.mExclSet(request.propertyIDs.length);
                for (int i = 0; i < request.propertyIDs.length; i++) {
                    PropertyDrawInstance property = form.getPropertyDraw(request.propertyIDs[i]);
                    PropertyColumn column = new PropertyColumn(property, deserializeDataKeysValues(request.columnKeys[i]));
                    if (i >= request.aggrProps)
                        mAggrProps.exclAdd(column);
                    else
                        mGroupProps.exclAdd(column);
                }
                setGroupMode = GroupMode.create(mGroupProps.immutable(), mAggrProps.immutable(), request.aggrType, form.instanceFactory);
            }
            groupObject.changeGroupMode(setGroupMode);
        }

        if(request.pageSize != null)
            groupObject.setPageSize(request.pageSize < 0 ? Settings.get().getPageSizeDefaultValue() : request.pageSize);

        if(request.forceRefresh)
            groupObject.forceRefresh();

        if(request.updateMode != null)
            groupObject.setUpdateMode(request.updateMode);

        if(request.listViewType != null)
            form.changeListViewType(groupObject, request.listViewType);
    }

    public ServerResponse pasteExternalTable(long requestIndex, long lastReceivedRequestIndex, final ArrayList<Integer> propertyIDs, final List<byte[]> columnKeys, final List<List<byte[]>> values, ArrayList<ArrayList<String>> rawValues, boolean forceGroupChange) throws RemoteException {
        return processPausableRMIContextRequest(requestIndex, lastReceivedRequestIndex, (stack, context) -> {
            List<PropertyDrawInstance> properties = new ArrayList<>();
            List<ImMap<ObjectInstance, DataObject>> keys = new ArrayList<>();
            for (int i =0; i < propertyIDs.size(); i++) {
                PropertyDrawInstance<?> property = form.getPropertyDraw(propertyIDs.get(i));
                properties.add(property);
                keys.add(deserializeDataKeysValues(columnKeys.get(i)));
            }

            if (logger.isDebugEnabled()) {
                logger.debug("pasteExternalTable Action");

                if (logger.isTraceEnabled()) {
                    for (int i = 0; i < propertyIDs.size(); i++) {
                        logger.trace(String.format("%s-%s", form.getPropertyDraw(propertyIDs.get(i)).getSID(), String.valueOf(columnKeys.get(i))));
                    }
                }
            }

            form.pasteExternalTable(properties, keys, values, rawValues, forceGroupChange, stack, context);
        });
    }

    public ServerResponse pasteMulticellValue(long requestIndex, long lastReceivedRequestIndex, final Map<Integer, List<byte[]>> bkeys, final Map<Integer, byte[]> bvalues, Map<Integer, String> rawValues) throws RemoteException {
        return processPausableRMIContextRequest(requestIndex, lastReceivedRequestIndex, (stack, context) -> {
            Map<PropertyDrawInstance, ImOrderMap<ImMap<ObjectInstance, DataObject>, Pair<Object, String>>> keysValues
                    = new HashMap<>();

            if (logger.isDebugEnabled())
                logger.debug("pasteMultiCellValue Action");
            
            for (Map.Entry<Integer, List<byte[]>> e : bkeys.entrySet()) {
                Integer propId = e.getKey();
                PropertyDrawInstance propertyDraw = form.getPropertyDraw(propId);
                Pair<Object, String> propValue = new Pair<>(deserializeObject(bvalues.get(propId)), rawValues.get(propId));

                MOrderMap<ImMap<ObjectInstance, DataObject>, Pair<Object, String>> propKeys = MapFact.mOrderMap();
                for (byte[] bkey : e.getValue()) {
                    
                    if(logger.isDebugEnabled())
                        logger.debug(String.format("propertyDraw: %s", propertyDraw.getSID()));

                    propKeys.add(deserializeDataKeysValues(bkey), propValue);
                }

                keysValues.put(propertyDraw, propKeys.immutableOrder());
            }

            form.pasteMulticellValue(keysValues, stack, context);
        });
    }

    public Pair<List<List<byte[]>>, ArrayList<ArrayList<String>>> copyExternalTable(long requestIndex, long lastReceivedRequestIndex, final List<Integer> propertyIDs, final List<byte[]> columnKeys) throws RemoteException {
        return processRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            try {
                List<PropertyDrawInstance> properties = new ArrayList<>();
                List<ImMap<ObjectInstance, DataObject>> keys = new ArrayList<>();
                for (int i = 0; i < propertyIDs.size(); i++) {
                    PropertyDrawInstance<?> property = form.getPropertyDraw(propertyIDs.get(i));
                    properties.add(property);
                    keys.add(deserializeDataKeysValues(columnKeys.get(i)));
                }

                if (logger.isDebugEnabled()) {
                    logger.debug("copyExternalTable Action");

                    if (logger.isTraceEnabled()) {
                        for (int i = 0; i < propertyIDs.size(); i++) {
                            logger.trace(String.format("%s-%s", form.getPropertyDraw(propertyIDs.get(i)).getSID(), String.valueOf(columnKeys.get(i))));
                        }
                    }
                }

                return form.copyExternalTable(properties, keys, getRemoteContext());
            } catch (Exception e) {
                throw new RemoteException("Error in copyExternalTable", e);
            }
        });
    }

    @Override
    public void setPropertyOrders(ExecutionStack stack, BatchRequest.SetPropertyOrders request) throws IOException, SQLException, SQLHandledException {
        MList<GroupObjectInstance> mChanged = ListFact.mList();
        for (Map.Entry<Integer, List<BatchRequest.SetPropertyOrders.PropertyOrder>> groupOrders : request.orders.entrySet()) {
            GroupObjectInstance groupObject = form.getGroupObjectInstance(groupOrders.getKey());

            if (logger.isDebugEnabled()) {
                logger.debug(String.format("setPropertyOrders: [ID: %1$d]", groupObject.getID()));
            }

            MOrderExclMap<PropertyColumn, Boolean> mOrders = MapFact.mOrderExclMap();
            for (BatchRequest.SetPropertyOrders.PropertyOrder order : groupOrders.getValue()) {
                PropertyDrawInstance<?> propertyDraw = form.getPropertyDraw(order.propertyID);
                if(propertyDraw != null) // a property the security policy hides is not on the form
                    mOrders.exclAdd(new PropertyColumn(propertyDraw, deserializeDataKeysValues(order.columnKey)), !order.ascending);
            }
            // a user event is for what the user changes: a group whose orders stay as they are - a tree sends all its
            // groups - fires none
            if (groupObject.setUserOrders(mOrders.immutableOrder()))
                mChanged.add(groupObject);
        }
        // ... and it fires once all the groups are set, as the client shows them: the first handler runs with every
        // group's orders set, and one that fails leaves them set
        for (GroupObjectInstance groupObject : mChanged.immutableList())
            form.fireOnUserActivity(stack, groupObject, UserEventObject.Type.ORDER);
    }

    public ColumnStatistics getStatistics(long requestIndex, long lastReceivedRequestIndex, final int groupObjectID, final StatisticsType type, final Integer propertyID, final byte[] columnKeys) throws RemoteException {
        return processRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            GroupObjectInstance groupObject = form.getGroupObjectInstance(groupObjectID);
            PropertyDrawInstance<?> propertyDraw = propertyID != null ? form.getPropertyDraw(propertyID) : null;

            ColumnStatistics result = form.getStatistics(groupObject, type, propertyDraw, deserializeKeysValues(columnKeys));

            if (logger.isDebugEnabled()) {
                logger.debug(String.format("getStatistics Action. GroupObjectID: %s. Type: %s. propertyDrawID: %s. Rows: %s. Filled: %s. Sum: %s", groupObject.getID(), type, propertyDraw != null ? propertyDraw.getSID() : null, result.rows, result.filled, result.sum));
            }

            return result;
        });
    }

    public byte[] groupData(long requestIndex, long lastReceivedRequestIndex, final Map<Integer, List<byte[]>> groupMap, final Map<Integer, List<byte[]>> sumMap,
                                                     final Map<Integer, List<byte[]>> maxMap, final boolean onlyNotNull) throws RemoteException {
        return processRMIContextRequest(requestIndex, lastReceivedRequestIndex, (stack, context) -> {
            List<Map<Integer, List<byte[]>>> inMaps = Arrays.asList(groupMap, sumMap, maxMap);
            List<ImOrderMap<Object, ImList<ImMap<ObjectInstance, DataObject>>>> outMaps = new ArrayList<>();
            for (Map<Integer, List<byte[]>> one : inMaps) {
                MOrderExclMap<Object, ImList<ImMap<ObjectInstance, DataObject>>> mOutMap = MapFact.mOrderExclMap(one.size());
                for (Map.Entry<Integer, List<byte[]>> oneEntry : one.entrySet()) {
                    PropertyDrawInstance<?> propertyDraw = form.getPropertyDraw(oneEntry.getKey());
                    MList<ImMap<ObjectInstance, DataObject>> mList = ListFact.mList();
                    if (propertyDraw != null) {
                        for (byte[] columnKeys : oneEntry.getValue()) {
                            mList.add(deserializeDataKeysValues(columnKeys));
                        }
                        mOutMap.exclAdd(propertyDraw, mList.immutableList());
                    } else
                        mOutMap.exclAdd(0, ListFact.EMPTY());
                }
                outMaps.add(mOutMap.immutableOrderCopy());
            }

            if (logger.isDebugEnabled()) {
                logger.debug("groupData Action");
            }

            Map<List<Object>, List<Object>> grouped = form.groupData(BaseUtils.immutableCast(outMaps.get(0)),
                    outMaps.get(1), BaseUtils.immutableCast(outMaps.get(2)), onlyNotNull, context);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            DataOutputStream outStream = new DataOutputStream(out);
            outStream.writeInt(grouped.size());
            for (Map.Entry<List<Object>, List<Object>> entry : grouped.entrySet()) {
                outStream.writeInt(entry.getKey().size());
                for (Object key : entry.getKey()) {
                    BaseUtils.serializeObject(outStream, key);
                }
                
                outStream.writeInt(entry.getValue().size());
                for (Object value : entry.getValue()) {
                    BaseUtils.serializeObject(outStream, value);
                }
            }
            
            return out.toByteArray();
        });
    }

    @Override
    public List<FormGrouping> readGroupings(long requestIndex, long lastReceivedRequestIndex, final String groupObjectSID) throws RemoteException {
        return processRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            if (logger.isDebugEnabled()) {
                logger.debug(String.format("readGroupings Action. GroupObjectSID: %s", groupObjectSID));
            }
            return form.readGroupings(groupObjectSID);
        });
    }

    @Override
    public void saveGrouping(long requestIndex, long lastReceivedRequestIndex, final FormGrouping grouping) throws RemoteException {
        processRMIRequest(requestIndex, lastReceivedRequestIndex, (EExecutionStackCallable<Void>) stack -> {

            if (logger.isDebugEnabled()) {
                logger.debug(String.format("readGroupings Action: [ID: %s]", grouping.groupObjectSID));
            }
            
            form.saveGrouping(grouping, stack);
            return null;
        });
    }

    @Override
    public void setUserFilters(ExecutionStack stack, BatchRequest.SetUserFilters request) throws IOException, SQLException, SQLHandledException {
        MOrderExclMap<GroupObjectInstance, ImList<UserFilterInstance>> mChanged = MapFact.mOrderExclMap();
        for (Integer gid : request.filters.keySet()) {
            GroupObjectInstance goi = form.getGroupObjectInstance(gid);

            MList<UserFilterInstance> mUserFilters = ListFact.mList();
            for (byte[] state : request.filters.get(gid))
                mUserFilters.add(UserFilterInstance.deserialize(new DataInputStream(new ByteArrayInputStream(state)), form));
            ImList<UserFilterInstance> userFilters = mUserFilters.immutableList();

            // a user event is for what the user changes: a group whose filters stay as they are - a tree sends all its
            // groups - fires none
            if (goi.setUserFilters(userFilters))
                mChanged.exclAdd(goi, userFilters);
        }
        // ... and it fires once all the groups are set, as the orders' do (setPropertyOrders)
        ImOrderMap<GroupObjectInstance, ImList<UserFilterInstance>> changed = mChanged.immutableOrder();
        for (int i = 0, size = changed.size(); i < size; i++) {
            GroupObjectInstance goi = changed.getKey(i);
            for (UserFilterInstance userFilter : changed.getValue(i)) {
                form.fireFilterPropertyChanged(userFilter.column.property.getSID(), stack);

                if (logger.isDebugEnabled()) {
                    logger.debug(String.format("set user filter: [CLASS: %1$s]", userFilter.filter.getClass()));
                    logger.debug(String.format("apply object: %s", goi));
                }
            }

            form.fireOnUserActivity(stack, goi, UserEventObject.Type.FILTER);
        }
    }

    // the index of the request of a batch being made, null while none is: a call's refusal names it (delayUserInteraction)
    private Integer currentBatchIndex;

    // the requests a BatchRequest kind holds, one or several - every client sends them so -, made in their order: one
    // processing, one answer - a request that fails stops the rest, and what those before it changed stays in the
    // session. Each is made by its body, a method of BatchRequest.Requests taking the stack it runs on: not a remote
    // method, which would be a request of its own, wrapped by the remote aspects
    @Override
    public ServerResponse executeBatch(long requestIndex, long lastReceivedRequestIndex, List<BatchRequest> requests) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            int index = 0;
            try {
                for (BatchRequest request : requests) {
                    currentBatchIndex = index++;
                    makeBatchRequest(stack, request.getClass().getSimpleName(), request);
                }
            } finally {
                currentBatchIndex = null;
            }
        });
    }

    // the remote call is the batch's, whatever requests it carries, so each of them is measured on its own: the
    // profiler takes it by its kind, as it takes a remote call by its method, and the stack shows its arguments
    @StackMessage("Batch request")
    @ThisMessage
    private void makeBatchRequest(ExecutionStack stack, @ParamMessage String kind, @ParamMessage(profile = false) BatchRequest request) throws Exception {
        request.make(this, stack);
    }

    @Override
    public void setRegularFilter(ExecutionStack stack, BatchRequest.SetRegularFilter request) throws SQLException, SQLHandledException {
        RegularFilterGroupInstance filterGroup = form.getRegularFilterGroup(request.groupID);
        // a user event is for what the user changes: the filter selected already fires none
        if (form.setRegularFilter(filterGroup, filterGroup.getFilter(request.filterID)))
            form.fireFilterGroupChanged(filterGroup.entity.getSID(), stack);
        if (logger.isDebugEnabled()) {
            logger.debug(String.format("set regular filter: [GROUP: %1$s]", request.groupID));
            logger.debug(String.format("filter ID: %s", request.filterID));
        }
    }

    @Override
    public void setViewFilters(ExecutionStack stack, BatchRequest.SetViewFilters request) throws IOException, SQLException, SQLHandledException {
        Set<FilterInstance> filtersInstances = new HashSet<>();
        GroupObjectInstance applyObject = form.getGroupObjectInstance(request.groupObjectID);
        for (byte[] state : request.filters)
            filtersInstances.add(UserFilterInstance.deserialize(new DataInputStream(new ByteArrayInputStream(state)), form).filter);
        applyObject.setViewFilters(filtersInstances);
        if (request.pageSize != null)
            applyObject.setPageSize(request.pageSize);
    }

    public String getCanonicalName() {
        return form.entity.getCanonicalName();
    }

    @Override
    public ServerResponse executeEventAction(long requestIndex, long lastReceivedRequestIndex, FormEvent formEvent, byte[] pushAsyncResult) throws RemoteException {
        return processPausableRMIContextRequest(requestIndex, lastReceivedRequestIndex, (stack, context) -> {

            if (logger.isDebugEnabled()) {
                logger.debug("executeEventAction");
            }

            FormServerEvent formServerEvent = FormServerEvent.getEventObject(formEvent);
            PushAsyncResult asyncResult = AsyncEventExec.deserializePush(pushAsyncResult,
                    () -> form.entity.getAsyncEventExec(formServerEvent, context));
            form.fireClientEvent(stack, formServerEvent, asyncResult);
        });
    }

    @Override
    public void setTabActive(ExecutionStack stack, BatchRequest.SetTabActive request) throws SQLException, SQLHandledException {
        if (logger.isDebugEnabled()) {
            logger.debug("setTabActive Action");
        }

        ComponentView tab = richDesign.findById(request.tabID);
        form.setTabActive(tab.getContainer(), tab);
        if (request.event)
            form.fireContainerEvent(stack, tab, false);
    }

    @Override
    public void changePropertyActive(ExecutionStack stack, BatchRequest.ChangePropertyActive request) throws IOException, SQLException, SQLHandledException {
        if (logger.isDebugEnabled()) {
            logger.debug("setPropertyActive Action");
        }

        List<FormInstance.ColumnSelection> changeSelectionColumns = null;
        if (request.changeSelectionProps != null)
            changeSelectionColumns = convertChangeSelectionColumns(request.changeSelectionProps, request.changeSelectionColumnKeys, request.changeSelectionValues);

        form.changePropertyActive(request.propertyID >= 0 ? form.entity.getPropertyDraw(request.propertyID) : null,
                request.columnKey != null ? deserializeDataKeysValues(request.columnKey) : null, request.focused, changeSelectionColumns, stack);
    }

    @Override
    public void selectAll(ExecutionStack stack, BatchRequest.SelectAll request) throws IOException, SQLException, SQLHandledException {
        GroupObjectInstance groupObject = form.getGroupObjectInstance(request.groupID);

        if (logger.isDebugEnabled()) {
            logger.debug(String.format("selectAll: [ID: %1$d]", groupObject.getID()));
        }

        form.selectAll(groupObject, convertChangeSelectionColumns(request.changeSelectionProps, request.changeSelectionColumnKeys, request.changeSelectionValues), stack);
    }

    @NotNull
    private List<FormInstance.ColumnSelection> convertChangeSelectionColumns(int[] changeSelectionProps, byte[][] changeSelectionColumnKeys, boolean[] changeSelectionValues) throws IOException {
        List<FormInstance.ColumnSelection> changeSelectionColumns;
        int size = changeSelectionProps.length;
        changeSelectionColumns = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            PropertyDrawEntity selectionProperty = form.entity.getPropertyDraw(changeSelectionProps[i]);
            ImMap<ObjectInstance, DataObject> selectionColumnKey = deserializeDataKeysValues(changeSelectionColumnKeys[i]);
            changeSelectionColumns.add(new FormInstance.ColumnSelection(selectionProperty, selectionColumnKey, changeSelectionValues[i]));
        }
        return changeSelectionColumns;
    }

    @Override
    public void setUserHidden(ExecutionStack stack, BatchRequest.SetUserHidden request) throws SQLException, SQLHandledException {
        if (logger.isDebugEnabled()) {
            logger.debug("setUserHidden Action");
        }

        ComponentView component = richDesign.findById(request.componentID);
        form.setUserHidden(component, request.hidden); // the client only sends user-hidable ids; a non-user-hidable one just adds ignored membership
        if (component instanceof ContainerView) // a hidden container — collapsed OR react-placed platform-drawn view — fires COLLAPSE, shown fires EXPAND
            form.fireContainerEvent(stack, (ContainerView) component, request.hidden);
    }

    @Override
    public ServerResponse saveUserPreferences(long requestIndex, long lastReceivedRequestIndex, final GroupObjectUserPreferences preferences, final boolean forAllUsers, final boolean completeOverride, final String[] hiddenProps) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {

            if (logger.isDebugEnabled()) {
                logger.debug("saveUserPreferences Action");
            }
            
            form.saveUserPreferences(stack, preferences, forAllUsers, completeOverride);
            
            form.refreshUPHiddenProperties(preferences.groupObjectSID, hiddenProps);
        });
    }

    @Override
    public ServerResponse refreshUPHiddenProperties(long requestIndex, long lastReceivedRequestIndex, final String groupObjectSID, final String[] propSids) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> form.refreshUPHiddenProperties(groupObjectSID, propSids));
    }

    @Override
    public void executeEventAction(ExecutionStack stack, BatchRequest.ExecuteEventAction request) throws IOException, SQLException, SQLHandledException {
        FormInstanceContext context = getRemoteContext();
        for (int j = 0; j < request.propertyIDs.length; j++) {
            PropertyDrawInstance propertyDraw = form.getPropertyDraw(request.propertyIDs[j]);
            ImMap<ObjectInstance, ? extends ObjectValue> keys = deserializeRowKeysValuesOrRefuse(request.fullKeys[j]);
            if(keys == null)
                continue;

            Function<AsyncEventExec, PushAsyncResult> asyncResult = null;
            byte[] pushAsyncResult = request.pushAsyncResults[j];
            if(pushAsyncResult != null) // a value the client supplies itself (a custom view's change) is pushed whatever the prediction is, and the server may have none
                asyncResult = asyncEventExec -> asyncEventExec != null ? asyncEventExec.deserializePush(pushAsyncResult) : null;

            logger.info(String.format("executeEventAction started: [ID: %1$d, SID: %2$s]", propertyDraw.getID(), propertyDraw.getSID()));
            form.executeEventAction(propertyDraw, request.actionSID, keys, request.eventSources[j], asyncResult, stack, context);
            logger.info(String.format("executeEventAction ended: [ID: %1$d, SID: %2$s]", propertyDraw.getID(), propertyDraw.getSID()));

            if (logger.isTraceEnabled()) {
                if (keys.size() > 0) {
                    logger.trace("   columnKeys: ");
                    for (int i = 0, size = keys.size(); i < size; i++) {
                        logger.trace(String.format("     %1$s == %2$s", keys.getKey(i), keys.getValue(i)));
                    }
                }
                logger.trace("   current object's values: ");
                for (ObjectInstance obj : form.getObjects()) {
                    logger.trace(String.format("     %1$s == %2$s", obj, obj.getObjectValue()));
                }
            }
        }
    }

    @Override
    public byte[] getAsyncValues(long requestIndex, long lastReceivedRequestIndex, int propertyID, byte[] fullKey, String actionSID, String value, int asyncIndex, int increaseValuesNeededCount) throws RemoteException {
        logger.info("getAsyncValues started: " + Thread.currentThread() + ", indices : (" + requestIndex + "," + lastReceivedRequestIndex + "," + asyncIndex + "), value : " + value);

        FormInstanceContext context = getRemoteContext();

        boolean wasInterrupted = false;
        try {
            // we're setting cacelable thread we're sure that global branch is used and it can be canceled without consequences
            // however in some cases we might wanna cancel pessimistic requests too (when statement supports that), but it may cause some troubles because there is no transaction, so the consequences are unpredictable (plus it's pretty rare case)
            Supplier<Boolean> setCancelableThread = () -> {
                synchronized (asyncLock) {
                    ServerLoggers.assertLog(asyncIndex <= asyncLastIndex, "ASYNC INDEX SHOULD BE LESS THAN ASYNC LAST INDEX");
                    if (asyncIndex == asyncLastIndex) {
                        asyncLastThread = Thread.currentThread();
                        return true;
                    }

                    return false;
                }
            };

            Result<String> actualValue = new Result<>(value);
            synchronized (asyncLock) { // we check asyncLastIndex even for pessimistic requests since we don't want useless requests
                if (asyncIndex >= asyncLastIndex) {
                    Thread interruptThread = asyncLastThread;
                    if (interruptThread != null && !Settings.get().isDisableAsyncValuesInterrupt()) {
                        asyncInterruptingThreads.add(interruptThread);
                        ThreadUtils.interruptThread(getContext(), interruptThread);
                    }
                    asyncLastIndex = asyncIndex;
                } else
                    actualValue.set(null); // canceling async values query, but we still need to register that request (in processRMIRequest)
            }

            Async[] result;
            if(requestIndex >= 0)
                result = processRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
                    // we need to recheck since asyncLastIndex can be updated and we don't need this query anymore (actualValue will be set to null)
                    synchronized (asyncLock) {
                        ServerLoggers.assertLog(asyncIndex <= asyncLastIndex, "ASYNC INDEX SHOULD BE LESS THAN ASYNC LAST INDEX");
                        if (asyncIndex != asyncLastIndex)
                            actualValue.set(null);
                    }

                    return getAsyncValues(propertyID, fullKey, actionSID, actualValue.result, false, setCancelableThread, increaseValuesNeededCount);
                });
            else
                result = getAsyncValues(propertyID, fullKey, actionSID, actualValue.result, true, setCancelableThread, increaseValuesNeededCount);

            if(result == null)
                return null;
            return serializeAsyncs(context, result);
        } catch (RemoteMessageException e) { // a row named by its key the group's list has not (deserializeRowKeysValues): the lookup's refusal
            throw e;
        } catch (Throwable t) { // interrupted for example
//            if(ExceptionUtils.getRootCause(t) instanceof InterruptedException)
            wasInterrupted = Thread.interrupted(); // we want to reset interrupted state, otherwise RemoteExceptionsAspect will rethrow InterruptedException to the client, where it is not always ignored (for example getPessimisticValues)

            ServerLoggers.sqlSuppLog(t);
//            throw Throwables.propagate(e);
        } finally {
            logger.info("getAsyncValues ended: " + Thread.currentThread() + ", indices : (" + requestIndex + "," + lastReceivedRequestIndex + "," + asyncIndex + ")");

            synchronized (asyncLock) {
                ServerLoggers.assertLog(asyncIndex <= asyncLastIndex, "ASYNC INDEX SHOULD BE LESS THAN ASYNC LAST INDEX");
                if(asyncLastIndex == asyncIndex)
                    asyncLastThread = null;

                // the problem is that thread.interrupt and Thread.interrupted are not synchronized
                // so if we see that thread was forced to be interrupted, but has not been interrupted yet, we do the sleep to "catch" it
                if(asyncInterruptingThreads.remove(Thread.currentThread()) && !wasInterrupted) {
                    try {
                        logger.info("getAsyncValues before 1 sleep: " + Thread.currentThread() + ", indices : (" + requestIndex + "," + lastReceivedRequestIndex + "," + asyncIndex + ")");
                        Thread.sleep(1000);
                        logger.info("getAsyncValues before 2 sleep: " + Thread.currentThread() + ", indices : (" + requestIndex + "," + lastReceivedRequestIndex + "," + asyncIndex + ")");
                        Thread.sleep(1000); // it seems that even if interrupt is done a tiny time before the first sleep, it's still not interrupted
                        logger.info("getAsyncValues after 2 sleep: " + Thread.currentThread() + ", indices : (" + requestIndex + "," + lastReceivedRequestIndex + "," + asyncIndex + ")");
                    } catch (InterruptedException e) {
                    }
                }
            }
        }
        return serializeAsyncs(context, new Async[] {Async.CANCELED});
    }

    private Thread asyncLastThread;
    private final Set<Thread> asyncInterruptingThreads = SetFact.mAddRemoveSet();
    private int asyncLastIndex = 0;
    private final Object asyncLock = new Object();

    public Async[] getAsyncValues(int propertyID, byte[] fullKey, String actionSID, String value, boolean optimistic, Supplier<Boolean> optimisticRun, int increaseValuesNeededCount) throws SQLException, SQLHandledException, IOException {
        if(value == null)
            return new Async[] {Async.CANCELED};

        PropertyDrawInstance propertyDraw = form.getPropertyDraw(propertyID);
        // a row named by its objects' values - a custom class's by its id - comes in the queued lookup only, under the
        // form's lock (GFormController.getAsyncValues): refused with what says so, which the lookup's catch lets through to
        // the client
        ImMap<ObjectInstance, ? extends ObjectValue> keys = deserializeRowKeysValues(fullKey);

        int neededCount = Settings.get().getAsyncValuesNeededCount();

        if (increaseValuesNeededCount > 0)
            neededCount += BaseUtils.roundToDegree(3, increaseValuesNeededCount);

        Async[] result = form.getAsyncValues(propertyDraw, keys, actionSID, value, neededCount, optimistic, optimisticRun, getRemoteContext(), getStack());

        if (logger.isDebugEnabled()) {
            logger.debug(String.format("getAsyncValues Action. propertyDrawID: %s. Result: %s", propertyDraw != null ? propertyDraw.getSID() : propertyID, result));
        }

        return result;
    }

    public ServerResponse executeNotificationAction(long requestIndex, long lastReceivedRequestIndex, final String notification) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> {
            RemoteFormListener remoteNavigator = getRemoteFormListener();
            if(remoteNavigator != null) {
                remoteNavigator.executeNotificationAction(form, stack, notification);
            }
        });
    }

    // именно непосредственно перед возвращением результата, иначе closeLater может сработать сильно раньше

    private boolean delayedHideFormSent;

    @Override
    protected ServerResponse prepareResponse(long requestIndex, List<ClientAction> pendingActions, ExecutionStack stack, boolean forceLocalEvents, boolean paused) {
        boolean delayedGetRemoteChanges = false;
        boolean delayedHideForm = false;
        List<DestroyFormClientAction> delayedDestroyForms = null;
        for(ClientAction action : pendingActions) {
            delayedGetRemoteChanges = delayedGetRemoteChanges || action instanceof AsyncGetRemoteChangesClientAction;
            delayedHideForm = delayedHideForm || action instanceof HideFormClientAction;
            if(action instanceof DestroyFormClientAction) {
                if(delayedDestroyForms == null)
                    delayedDestroyForms = new ArrayList<>();
                delayedDestroyForms.add((DestroyFormClientAction) action);
            }
        }

        if(delayedHideForm)
            delayedHideFormSent = true;

        // the first check can cause some undesirable effects when we have sync call and after there is an async call
        // (for example there is difference in web and desktop client behaviour: DIALOG some change that requires a lot of time to update form, from which the call is made - then that form will have "gained focus" event, in web that call will be before continue, and in desktop after)
        // in that case sync call will get no data, and all the work async call will do the work (in upper example, in web there will be no busy dialog, and in desktop there will be oone)
        // however so far it doesn't seem to be a problem (to solve it we have to pass if the call is sync / async and delay getting remote changes only for async changes)
        if (!paused && getInvocationsCount() <= 1 && !delayedGetRemoteChanges)
            pendingActions.addAll(0, getFormChangesActions(requestIndex, stack, forceLocalEvents).toJavaList());

        if(delayedDestroyForms != null) {
            if (paused) // delaying destroy to allow actions after hide to be handled properly
                pendingActions.removeAll(delayedDestroyForms);
            else {
                ServerLoggers.remoteLifeLog("FORM DELAYED DESTROY : " + this);

                form.cleanViews();

                deactivateAndCloseLater(false);
            }
        }

        ServerResponse result = new ServerResponse(requestIndex, pendingActions.toArray(new ClientAction[pendingActions.size()]), paused);
        pendingActions.clear();
        if(delayedDestroyForms != null && paused) // delaying destroy, first check - optimization
            pendingActions.addAll(delayedDestroyForms);

        return result;
    }

    @NotNull
    private ImList<ClientAction> getFormChangesActions(long requestIndex, ExecutionStack stack, boolean forceLocalEvents) {
        MList<ClientAction> mResultActions = ListFact.mList();
        byte[] formChanges = getFormChangesByteArray(stack, getRemoteContext(), forceLocalEvents, mResultActions);
        mResultActions.add(new ProcessFormChangesClientAction(requestIndex, formChanges));
        return mResultActions.immutableList();
    }

    public byte[] getFormChangesByteArray(ExecutionStack stack, FormInstanceContext context, boolean forceLocalEvents, MList<ClientAction> resultActions) {
        try {
            FormChanges formChanges;
            if(isDeactivated() || delayedHideFormSent) // formWillBeClosed
                formChanges = FormChanges.EMPTY;
            else
                formChanges = form.getChanges(stack, context, forceLocalEvents, resultActions);

            if (logger.isDebugEnabled()) {
                logger.debug("getFormChanges");
                if (logger.isTraceEnabled()) {
                    formChanges.logChanges(form, logger);
                }
            }

            return formChanges.serialize(context);
        } catch (Exception e) {
            throw Throwables.propagate(e);
        }
    }

    public void delayUserInteraction(ClientAction action, String message) {
        if(currentInvocationExternal) {
            if(action instanceof UpdateEditValueClientAction || action instanceof AsyncGetRemoteChangesClientAction) // in external CHANGE state is updated at once on a client, we don't need to reupdate it
                return;
            if(message != null) // we'll proceed this message in popLogMessage
                return;
            if(action instanceof ControllerExceptionClientAction && ((ControllerExceptionClientAction) action).cancelled) // no call waits for a cancellation here
                return;
        }
        delayUserInteraction(action);
    }

    // a refusal is of one request of the batch, whether the form refuses a row here or an input refuses a value
    // (InputAction.resolveValues): the client knows which call made that request
    @Override
    public void delayUserInteraction(ClientAction action) {
        if (action instanceof ControllerExceptionClientAction)
            ((ControllerExceptionClientAction) action).batchIndex = currentBatchIndex;
        super.delayUserInteraction(action);
    }

    public Object requestUserInteraction(ClientAction action) {
        if (currentInvocationExternal && action instanceof ConfirmClientAction) // temporary for formCancel
            return JOptionPane.YES_OPTION;
        return super.requestUserInteraction(action);
    }

    public FormClientData initClientData(ExecutionStack stack) throws SQLException, SQLHandledException {
        FormInstanceContext context = getRemoteContext();
        // the first actions last: the user preferences read before them set the columns the user hides, which the first
        // reading leaves out
        return new FormClientData(getSID(), getCanonicalName(), getUserPreferences(), getRichDesignByteArray(context), form.options.getInputGroupObjects(), getFirstActions(stack, context));
    }

    // null - the client asks for the changes itself, and that request ends the form's init
    private ClientAction[] getFirstActions(ExecutionStack stack, FormInstanceContext context) throws SQLException, SQLHandledException {
        if (Settings.get().isDisableFirstChangesOptimization())
            return null;
        // the first changes, then the actions the first reading makes - a LOCALASYNC form's AsyncGetRemoteChanges, which
        // has its local events handled once the changes are shown. Not in the order of an answer of the form
        // (getFormChangesActions): an action that sends a request may have its answer applied before the actions after
        // it run - a desktop client answers a request at once when its queue is full -, and the first changes, read
        // earlier, would overwrite it
        MList<ClientAction> mReadingActions = ListFact.mList();
        byte[] changes = getFormChangesByteArray(stack, context, false, mReadingActions);
        ImList<ClientAction> actions = ListFact.add(new ProcessFormChangesClientAction(-1, changes), mReadingActions.immutableList());
        // then asking for the changes again, if the form's init - its ON INIT, this reading - kept what it addresses to
        // its client: that request runs it. With nothing kept, the init ends with the open
        if (form.hasInitInteractions())
            actions = actions.addList(new AsyncGetRemoteChangesClientAction(false));
        else
            form.endInit();
        return actions.toArray(new ClientAction[actions.size()]);
    }

    @Override
    protected String notSafeToString() {
        return "RF[" + form + "]";
    }

    @Override
    protected Set<Thread> getAllContextThreads() {
        RemoteFormListener remoteNavigator = getRemoteFormListener();
        if(remoteNavigator != null) {
            return remoteNavigator.getAllContextThreads();
        } else
            return null;
    }

    public JSONObject getFormChangesExternal(ExecutionStack stack, FormInstanceContext context) {
        try {
            FormChanges formChanges;
            if(getInvocationsCount() > 1 || isDeactivated())
                formChanges = FormChanges.EMPTY;
            else
                formChanges = form.getChanges(stack, context);
            // should use formatJSON and getIntegrationSID
            // if group consists of one object and their sids are equal put value
            // if there are no gridObjects, we can use GroupObjectInstance.keys instead
            return formChanges.serializeExternal(context);
        } catch (Exception e) {
            throw Throwables.propagate(e);
        }
    }

    @IdentityLazy
    public FormEntity.MetaExternal getMetaExternal() {
        return form.entity.getMetaExternal(FormInstanceContext.CACHE(form.entity)); // ServerContext.FORM(this)
    }

    private boolean currentInvocationExternal = false;

    private interface RMIRequestCallable<T> {
        T call(ExecutionStack stack, FormInstanceContext context) throws Exception;
    }
    private interface RMIRequestRunnable {
        void run(ExecutionStack stack, FormInstanceContext context) throws Exception;
    }
    protected <T> T processRMIContextRequest(long requestIndex, long lastReceivedRequestIndex, final RMIRequestCallable<T> request) throws RemoteException {
        return processRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> request.call(stack, getRemoteContext()));
    }
    protected ServerResponse processPausableRMIContextRequest(final long requestIndex, long lastReceivedRequestIndex, final RMIRequestRunnable runnable) throws RemoteException {
        return processPausableRMIRequest(requestIndex, lastReceivedRequestIndex, stack -> runnable.run(stack, getRemoteContext()));
    }

    @Override
    public Pair<Long, String> changeExternal(final long requestIndex, long lastReceivedRequestIndex, final String json) throws RemoteException {
        RemoteNavigator.refuseFormAPI();
        return processRMIContextRequest(requestIndex, lastReceivedRequestIndex, (stack, context) -> {
            assert !currentInvocationExternal;
            currentInvocationExternal = true;
            try {
                JSONObject modify = new JSONObject(json);

                // changing current objects (before properties, to have relevant current objects); stays OUTSIDE the log processor
                ImMap<ObjectInstance, ObjectValue> currentObjects = changeExternalCurrentObjects(modify, stack);

                AbstractContext.ListLogMessageProcessor logProcessor = new AbstractContext.ListLogMessageProcessor();
                ThreadLocalContext.pushLogMessage(logProcessor);
                try {
                    changeExternalProperties(modify, currentObjects, stack, context);
                } finally {
                    ThreadLocalContext.popLogMessage();
                    if(form.dataChanged) // just for optimization purposes (otherwise just any change property / exec action would do)
                        form.BL.LM.getLogMessage().change(DataSession.getLogMessage(ListFact.fromJavaList(logProcessor.messages), true), form);
                }

                return new Pair<>(requestIndex, getFormChangesExternal(stack, context).toString());
            } finally {
                currentInvocationExternal = false;
            }
        });
    }

    // @lsfusion/core change-object decode used by changeExternal (JSON path).
    // pass 1: set current objects from each group's "value" (must run before the property pass).
    private ImMap<ObjectInstance, ObjectValue> changeExternalCurrentObjects(JSONObject modify, ExecutionStack stack) throws ParseException, SQLException, SQLHandledException {
        MExclMap<ObjectInstance, ObjectValue> mCurrentObjects = MapFact.mExclMap();
        Iterator<String> modifyKeys = modify.keys();
        while (modifyKeys.hasNext()) {
            String modifyKey = modifyKeys.next();
            Object modifyValue = modify.get(modifyKey);
            if (modifyValue instanceof JSONObject) { // group objects
                Object value = ((JSONObject) modifyValue).opt("value");
                if (value != null) // in current js interface value is passed for all objects, but in theory it will work even when there are not all values
                    changeGroupObjectValue(modifyKey, value, stack, mCurrentObjects);
            }
        }
        return mCurrentObjects.immutable();
    }

    // pass 2: apply each property change / action (everything except the group "value").
    private void changeExternalProperties(JSONObject modify, ImMap<ObjectInstance, ObjectValue> currentObjects, ExecutionStack stack, FormInstanceContext context) throws SQLException, SQLHandledException, ParseException {
        Iterator<String> modifyKeys = modify.keys();
        while (modifyKeys.hasNext()) {
            String groupObjectOrProperty = modifyKeys.next();
            Object modifyValue = modify.get(groupObjectOrProperty);
            if (modifyValue instanceof JSONObject) { // group objects
                JSONObject groupObjectModify = (JSONObject) modifyValue;
                Iterator<String> propertyKeys = groupObjectModify.keys();
                while (propertyKeys.hasNext()) {
                    String propertyName = propertyKeys.next();
                    if (!propertyName.equals("value"))
                        changePropertyOrExecAction(groupObjectOrProperty, propertyName, groupObjectModify.get(propertyName), currentObjects, stack, context);
                }
            } else // properties without group
                changePropertyOrExecAction(null, groupObjectOrProperty, modifyValue, currentObjects, stack, context);
        }
    }

    // form controller (CUSTOM / INTERNAL CLIENT) exec/eval/change live in the shared base RemoteRequestObject;
    // here we supply only the form-specific execution context. See GFORM-CONTROLLER-EXEC-EVAL-PLAN §5/§12.
    @Override
    protected BusinessLogics getControllerBL() {
        return form.BL;
    }

    // the module of the form (FormEntity.getCustomizeLM)
    @Override
    protected EvalScriptingLogicsModule getCustomizeLM() {
        return form.entity.getCustomizeLM(form.openerLM);
    }

    @Override
    protected SecurityPolicy getSecurityPolicy() {
        return form.securityPolicy;
    }

    // API gate, delegating to the single core impl in RemoteConnection (enableAPI / @api / canDeriveAPIAccess +
    // anonymous) so it can't drift from /exec /eval; HTTP-only pre-gate bypasses (@noauth, signed-payload,
    // postponed authException) don't apply to an authenticated in-form call. See §6.
    @Override
    protected void controllerGate(boolean apiAnnotation) {
        String tokenString = form.session.sql.contextProvider.getCurrentAuthToken();
        AuthenticationToken token = tokenString != null ? new AuthenticationToken(tokenString) : AuthenticationToken.ANONYMOUS;
        RemoteConnection.checkAPIAccess(form.securityPolicy, token, form.BL, apiAnnotation, false);
    }

    // form API allow-list (issue #1650): an entry is reachable by its alias, or by any name that resolves to the
    // entry's target canonical name; a matched entry skips the @api/enableAPI gate (formAuthorized). action selects
    // the kind: exec needs an action entry, change a property entry (a wrong-kind local name is reported, not silently
    // resolved the other way).
    @Override
    protected ControllerResolved resolveController(String name, boolean action) {
        FormEntity.FormAPIEntry entry = form.entity.getAPIByLocalName(name);
        if(entry != null) {
            if(entry.isAction() != action)
                throw new RuntimeException("Form API entry '" + name + "' is " + (entry.isAction() ? "an action; use exec" : "a property; use change"));
            return new ControllerResolved(entry.lap, true);
        }
        ControllerResolved global = super.resolveController(name, action);
        if(global.lap != null && form.entity.hasAPI(global.lap.getActionOrProperty()))
            return new ControllerResolved(global.lap, true);
        return global;
    }

    // the controller runs in the form's PERSISTENT session (so the base drops the stale result before each run)
    // and serializes the result value with the form context
    @Override
    protected ClientAction runControllerRequest(ExecutionStack stack, ControllerBody body) throws SQLException, SQLHandledException, ParseException, IOException {
        return body.run((ExecutionEnvironment) form, getRemoteContext());
    }

    private static Object formatJSON(ObjectInstance object, ObjectValue value) {
        return formatJSONNull(object.getType(), value.getValue());
    }

    private static Object parseJSON(ObjectInstance object, Object value) throws ParseException {
        return object.getType().parseJSON(value);
    }

    private static boolean isSimpleGroup(GroupObjectInstance groupObject) {
        return groupObject.objects.size() == 1 && groupObject.getIntegrationSID().equals(groupObject.objects.single().getIntegrationSID());
    }

    // we need nulls in external interface to override not null values (while updating)
    public static Object formatJSONNull(Type type, Object value) {
        Object jsonValue = type.formatJSON(value);
        return jsonValue != null ? jsonValue : JSONObject.NULL;
    }

    public static Object formatJSON(GroupObjectInstance group, ImMap<ObjectInstance, ? extends ObjectValue> gridObjectRow) {
        if (isSimpleGroup(group)) {
            ObjectInstance object = group.objects.single();
            return formatJSON(object, gridObjectRow.get(object));
        }

        JSONObject result = new JSONObject();
        for (ObjectInstance object : group.objects)
            result.put(object.getIntegrationSID(), formatJSON(object, gridObjectRow.get(object)));
        return result;
    }

    private static ImMap<ObjectInstance, Object> parseJSON(GroupObjectInstance group, Object values) throws ParseException {
        if(isSimpleGroup(group)) {
            ObjectInstance object = group.objects.single();
            return MapFact.singleton(object, parseJSON(object, values));
        }

        final JSONObject jsonObject = (JSONObject) values;
        ImValueMap<ObjectInstance, Object> mvResult = group.objects.mapItValues();// exception
        for(int i=0,size=group.objects.size();i<size;i++) {
            ObjectInstance object = group.objects.get(i);
            mvResult.mapValue(i, parseJSON(object, jsonObject.get(object.getIntegrationSID())));
        }
        return mvResult.immutableValue();
    }

    private static ImMap<ObjectInstance, ? extends ObjectValue> parseJSON(GroupObjectInstance groupObject, DataSession session, Object values) throws ParseException, SQLException, SQLHandledException {
        ImMap<ObjectInstance, Object> valueObjects = parseJSON(groupObject, values);
        ImMap<ObjectInstance, ? extends ObjectValue> valueToSet = groupObject.findGroupObjectValue(valueObjects);
        if(valueToSet == null) { // group object is in panel or objects are not in grid (it's possible with external api) 
            valueToSet = getObjectValues(session, valueObjects);
            if(valueToSet.size() < valueObjects.size()) // if there are not all valueObjects, change group object to null (assertion in GroupObjectInstance.change requires this)
                valueToSet = MapFact.EMPTY();
        }
        return valueToSet;
    }

    private Pair<ObjectInstance, Boolean> getNewDelete(String groupSID, String propertySID) {
        GroupObjectInstance groupObject = form.getGroupObjectInstanceIntegration(groupSID);
        PropertyDrawInstance<?> propertyDraw = form.getPropertyDrawIntegration(groupSID, propertySID);

        FormEntity.MetaExternal metaExternal = getMetaExternal();
        Boolean newDelete = metaExternal.groups.get(groupObject.entity).props.get(propertyDraw.entity).newDelete;
        if(newDelete != null)
            return new Pair<>(groupObject.objects.single(), newDelete);
        return null;
    }

    private void changeGroupObjectValue(String groupSID, Object values, ExecutionStack stack, MExclMap<ObjectInstance, ObjectValue> mCurrentObjects) throws ParseException, SQLException, SQLHandledException {
        GroupObjectInstance groupObject = form.getGroupObjectInstanceIntegration(groupSID);
        DataSession session = form.session;

        boolean change = true;
        if(values instanceof JSONArray) {
            change = false;
            values = ((JSONArray)values).get(0);
        }

        ImMap<ObjectInstance, ? extends ObjectValue> objectValues = parseJSON(groupObject, session, values);
        mCurrentObjects.exclAddAll(objectValues);
        if(change)// there is no addSeek so maybe we should use forceChangeObject instead of change
            groupObject.change(objectValues, form, stack, null);
    }

    private void changePropertyOrExecAction(String groupSID, String propertySID, final Object value, ImMap<ObjectInstance, ? extends ObjectValue> currentObjects, ExecutionStack stack, FormInstanceContext context) throws SQLException, SQLHandledException, ParseException {
        PropertyDrawInstance propertyDraw = form.getPropertyDrawIntegration(groupSID, propertySID);

        PushAsyncResult asyncResult = null;
        if(propertyDraw.isProperty(context)) {
            asyncResult = new PushExternalInput(type -> {
                try {
                    return InputResult.singleValue(type.parseJSON(value), type);
                } catch (ParseException e) {
                    throw Throwables.propagate(e);
                }
            });

            // it's tricky here, unlike changeGroupObject, changeProperty is cancelable, i.e. its change may be canceled, but there will be no undo change in getChanges
            // so there are 2 ways store previous values on client (just like it is done now on desktop and web-client, which is not that easy task), or just force that property reread
            // we'll try that approach on external api, if it works fine, maybe we'll change corresponding behaviour on desktop and web-client
            form.forcePropertyDrawUpdate(propertyDraw);
        } else {
            Pair<ObjectInstance, Boolean> newDelete;
            if(groupSID != null && (newDelete = getNewDelete(groupSID, propertySID)) != null) {
                if(newDelete.second)
                    asyncResult = new PushAsyncAdd((DataObject) currentObjects.get(newDelete.first));

                // see comment above
                newDelete.first.groupTo.forceUpdateKeys();
            }
        }
        final PushAsyncResult fAsyncResult = asyncResult;
        form.executeExternalEventAction(propertyDraw, currentObjects, asyncEventExec -> fAsyncResult, stack, context, EventSource.CUSTOM);
    }

    // будем считать что если unreferenced \ finalized то форма точно также должна закрыться ???
    @Override
    protected void onClose() {
        try {
            form.explicitClose();
        } catch (Throwable t) {
            ServerLoggers.sqlSuppLog(t);
        }

        super.onClose();

        // важно делать после, чтобы закрытие navigator'а (а значит и sql conection'а) было после того как закрылись все формы
        RemoteFormListener listener = getRemoteFormListener();
        if (listener != null) {
            listener.formClosed(this);
        }
    }

    // remote calls
    public FormInstanceContext getRemoteContext() {
        return form.context;
    }

    @Override
    public Object getProfiledObject() {
        return form.entity;
    }
}

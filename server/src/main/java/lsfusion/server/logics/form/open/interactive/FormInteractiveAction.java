package lsfusion.server.logics.form.open.interactive;

import lsfusion.base.Result;
import lsfusion.base.col.ListFact;
import lsfusion.base.col.interfaces.immutable.*;
import lsfusion.base.col.interfaces.mutable.MList;
import lsfusion.interop.form.FormActivateType;
import lsfusion.interop.form.*;
import lsfusion.server.data.sql.exception.SQLHandledException;
import lsfusion.server.data.value.NullValue;
import lsfusion.server.data.value.ObjectValue;
import lsfusion.server.language.property.LP;
import lsfusion.server.logics.action.Action;
import lsfusion.server.logics.action.controller.context.ExecutionContext;
import lsfusion.server.logics.action.flow.ChangeFlowType;
import lsfusion.server.logics.action.flow.FormChangeFlowType;
import lsfusion.server.logics.action.implement.ActionMapImplement;
import lsfusion.server.logics.form.interactive.FormCloseType;
import lsfusion.server.logics.form.interactive.ManageSessionType;
import lsfusion.server.logics.form.interactive.action.FormOptions;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapEventExec;
import lsfusion.server.logics.form.interactive.action.async.map.AsyncMapOpenForm;
import lsfusion.server.logics.form.interactive.action.input.RequestResult;
import lsfusion.server.logics.form.interactive.design.ComponentView;
import lsfusion.server.logics.form.interactive.instance.FormInstance;
import lsfusion.server.logics.form.interactive.instance.object.ObjectInstance;
import lsfusion.server.logics.form.open.FormAction;
import lsfusion.server.logics.form.open.FormSelector;
import lsfusion.server.logics.form.open.ObjectSelector;
import lsfusion.server.logics.form.stat.FormSelectTop;
import lsfusion.server.logics.navigator.window.FormsWindow;
import lsfusion.server.logics.form.struct.FormEntity;
import lsfusion.server.logics.form.struct.filter.ContextFilterInstance;
import lsfusion.server.logics.form.struct.filter.ContextFilterSelector;
import lsfusion.server.logics.form.struct.object.ObjectEntity;
import lsfusion.server.logics.property.Property;
import lsfusion.server.logics.property.classes.ClassPropertyInterface;
import lsfusion.server.logics.property.oraction.PropertyInterface;
import lsfusion.server.physics.admin.Settings;
import lsfusion.server.physics.dev.i18n.LocalizedString;

import java.sql.SQLException;
import java.util.function.Consumer;

public class FormInteractiveAction<O extends ObjectSelector> extends FormAction<O> {

    // INPUT
    private final ImList<O> inputObjects;
    private final ImList<LP> inputProps;    
    private final ImList<Boolean> inputNulls;

    private final Boolean syncType;
    private final WindowFormType windowType;

    private ShowFormType getShowFormType(boolean syncType) {
        if (windowType == null)
            return getDefaultShowFormType(syncType);

        if (windowType instanceof ContainerWindowFormType) {
            return new ContainerShowFormType((ContainerWindowFormType) windowType);
        } else if (windowType instanceof DockedWindowFormType) { // docked: into the window it names, or System.forms when it names none
            return new DockedShowFormType(((DockedWindowFormType) windowType).window, syncType);
        } else {
            if (syncType) {
                switch ((ModalityWindowFormType) windowType) {
                    case FLOAT:
                        return getFloatShowFormType();
                    case EMBEDDED:
                        return ModalityShowFormType.EMBEDDED;
                    case POPUP:
                        return ModalityShowFormType.POPUP;
                    default:
                        throw new UnsupportedOperationException();
                }
            } else
                switch ((ModalityWindowFormType) windowType) {
                    case FLOAT:
                        return getFloatShowFormType();
                    default: // an asynchronous EMBEDDED or POPUP has no editor to sit in, and falls back to a tab
                        return getDefaultShowFormType(false);
                }
        }
    }

    // with no window named, or IN a container the form in context has not: a floating window waited for, a tab otherwise
    private ShowFormType getDefaultShowFormType(boolean syncType) {
        return syncType ? getFloatShowFormType() : new DockedShowFormType(FormsWindow.DEFAULT_DOCKED_WINDOW_NAME, false);
    }

    private ShowFormType getFloatShowFormType() {
        return inputObjects.isEmpty() ? ModalityShowFormType.MODAL : ModalityShowFormType.DIALOG_MODAL;
    }

    // SYSTEM ACTIONS
    private final ManageSessionType manageSession;
    private final Boolean noCancel;

    // NAVIGATOR
    private final FormActivateType activateType;

    private final boolean readOnly;
    private final boolean checkOnOk;

    private final String formId;

    private final ActionMapImplement<?, ClassPropertyInterface> initAction;

    public <C extends PropertyInterface> FormInteractiveAction(LocalizedString caption,
                                                               FormSelector<O> form,
                                                               final ImList<O> objectsToSet, final ImList<Boolean> nulls,
                                                               ImList<O> inputObjects, ImList<LP> inputProps, ImList<Boolean> inputNulls,
                                                               ImOrderSet<C> orderInterfaces, ImSet<ContextFilterSelector<C, O>> contextFilters,
                                                               Consumer<ImRevMap<C, ClassPropertyInterface>> mapContext,
                                                               ManageSessionType manageSession,
                                                               Boolean noCancel,
                                                               Boolean syncType,
                                                               WindowFormType windowType,
                                                               FormActivateType activateType,
                                                               boolean checkOnOk,
                                                               boolean readOnly,
                                                               String formID,
                                                               Result<ActionMapImplement<?, ClassPropertyInterface>> mappedInitAction) {
        super(caption, form, objectsToSet, nulls, orderInterfaces, contextFilters, mapContext, FormSelectTop.NULL());

        this.inputObjects = inputObjects;
        this.inputProps = inputProps;
        this.inputNulls = inputNulls;
        assert !inputProps.containsNull();

        this.syncType = syncType;
        this.windowType = windowType;

        this.activateType = activateType;

        this.manageSession = manageSession;
        this.noCancel = noCancel;

        this.readOnly = readOnly;
        this.checkOnOk = checkOnOk;

        this.formId = formID;
        this.initAction = mappedInitAction != null ? mappedInitAction.result : null;
    }
    
    private boolean isShowDrop() {
        for(Boolean inputNull : inputNulls)
            if (inputNull)
                return true;
        return false;
    }

    protected boolean isSync() {
        return true;
    }

    private boolean heuristicSyncType(ExecutionContext<ClassPropertyInterface> context, Boolean syncType) {
        if(syncType != null)
            return syncType;
        FormInstance formInstance;
        return context.hasMoreSessionUsages || ((formInstance = context.getFormInstance(false, false)) != null && formInstance.isModal()) || (windowType != null && windowType.isModal());
    }

    //todo: same as above
    private boolean heuristicSyncType() {
        return true;
    }

    @Override
    protected void executeInternal(FormEntity form, ImMap<ObjectEntity, ? extends ObjectValue> mapObjectValues, ExecutionContext<ClassPropertyInterface> context, ImRevMap<ObjectEntity, O> mapObjects, ImSet<ContextFilterInstance> contextFilters) throws SQLException, SQLHandledException {
        ImRevMap<O, ObjectEntity> mapRevObjects = mapObjects.reverse();

        // sync and modality types
        boolean syncType = heuristicSyncType(context, this.syncType);
        ShowFormType showFormType = getShowFormType(syncType);

        // IN takes the container the design of the form in context has - a customized copy's own -, and with none - another
        // form, or no form - the form is shown as with no IN. Sacrificed: a form shown IN a container of another keeps no link
        // to that form, so a SHOW ... IN naming that form's container from it, even of itself again as it closes, opens as
        // with no IN, unless its own design has the container
        if (showFormType instanceof ContainerShowFormType) {
            FormInstance contextForm = context.getFormInstance(false, false);
            ContainerWindowFormType containerType = contextForm != null ? contextForm.entity.getExEntity(((ContainerShowFormType) showFormType).windowType) : null;
            if (containerType != null) {
                ComponentView container = containerType.container;
                // The inserted form has no entry a React view can draw, so the platform must draw the container's content.
                if (container.getContentReactPlace() != null)
                    throw new RuntimeException("cannot SHOW a form IN container '" + container.getSID() + "', whose content a CUSTOM REACT"
                            + " component draws: give it custom = NULL for the platform to draw it and place it with <Platform>");
                showFormType = new ContainerShowFormType(containerType);
            } else
                showFormType = getDefaultShowFormType(syncType);
        }

        // The client reused a form at click time. Only this matching open is answered by that activation;
        // the surrounding action, its permissions and its aspects still execute on the server.
        if (!syncType && !showFormType.isModal() && showFormType.getWindowType() instanceof DockedWindowFormType
                && context.isPushedActivatedForm(form.getCanonicalName(), formId,
                        ((DockedWindowFormType) showFormType.getWindowType()).window, activateType))
            return;

        ImList<ObjectEntity> resolvedInputObjects = inputObjects.mapList(mapRevObjects);

        if(!Settings.get().isNoExecuteLocalEventsOnFormShowFallback())
            // we need to execute it before changing session scope (adding extra form in registerForm) to align prev values in the global context with prev values in this extra form
            context.executeSessionEvents();

        FormInstance newFormInstance = context.createAndRequestFormInstance(form, mapObjectValues,
                new FormOptions(noCancel, manageSession, showFormType, resolvedInputObjects.getCol().toSet(), contextFilters, readOnly, activateType,
                        syncType, isShowDrop(), checkOnOk, formId,
                        initAction != null ? initAction.getValueImplement(context.getKeys(), null, null) : null));
        if (syncType) {
            FormCloseType formResult = newFormInstance.getFormResult();

            ImList<RequestResult> result = null;
            if(formResult != FormCloseType.CLOSE) {
                MList<RequestResult> mResult = ListFact.mList(resolvedInputObjects.size());
                for (int i = 0; i < resolvedInputObjects.size(); i++) {
                    ObjectEntity inputObject = resolvedInputObjects.get(i);
                    ObjectInstance object = newFormInstance.instanceFactory.getExInstance(inputObject);

                    ObjectValue chosenValue = (formResult == FormCloseType.OK ? object.getObjectValue() : NullValue.instance);
                    mResult.add(new RequestResult(chosenValue, object.getType(), inputProps.get(i)));
                }
                result = mResult.immutableList();
            }
            context.writeRequested(result);
        }
    }

    @Override
    protected ImMap<Property, Boolean> aspectChangeExtProps(ImSet<Action<?>> recursiveAbstracts) {
        return getRequestChangeExtProps(inputObjects.size(), i -> inputObjects.get(i).getType(), inputProps::get);
    }

    @Override
    public boolean hasFlow(ChangeFlowType type, ImSet<Action<?>> recursiveAbstracts) {
        if(type instanceof FormChangeFlowType && !readOnly) {
            FormEntity form = getForm();

            ImSet<FormEntity> recursionGuard = ((FormChangeFlowType) type).recursionGuard;
            ImSet<FormEntity> newRecursionGuard = recursionGuard.merge(form);
            if (newRecursionGuard.size() > recursionGuard.size() &&
                !form.hasNoChange(new FormChangeFlowType(newRecursionGuard)))
                return true;
        }
        if(type == ChangeFlowType.INTERACTIVEFORM && !(windowType != null && windowType.isEditing()))
            return true;
        if(type == ChangeFlowType.INTERACTIVEWAIT || type == ChangeFlowType.INTERACTIVEAPI)
            return true;
        if(type == ChangeFlowType.NEEDMORESESSIONUSAGES && syncType == null)
            return true;
        if(type == ChangeFlowType.NOGROUPCHANGE)
            return true;
        return super.hasFlow(type, recursiveAbstracts);
    }

//    @Override
//    public ImSet<Action> getDependActions() {
//        return getForm().getPropertyDrawsList().
//                filterOrder((PropertyDrawEntity element) -> element.getValueActionOrProperty() instanceof ActionObjectEntity).getSet().
//                mapSetValues(propertyDrawEntity -> (Action)propertyDrawEntity.getValueActionOrProperty().property);
//    }


    // modal: whether the opener waits for the form. A docked form it waits for is docked-modal; a floating one it does
    // not wait for (FLOAT NOWAIT) leaves the page around it in use, and so has to the window the client shows for it
    // until the form comes, which the form then arrives in
    @Override
    public AsyncMapEventExec<ClassPropertyInterface> calculateAsyncEventExec(boolean optimistic, ImSet<Action<?>> recursiveAbstracts) {
        boolean syncType = this.syncType != null ? this.syncType : heuristicSyncType();
        ShowFormType showFormType = getShowFormType(syncType); // IN as declared: its container is taken in the form the property is on (AsyncMapOpenForm.map)
        return new AsyncMapOpenForm<>(form, activateType, formId, showFormType.isModal() && syncType, showFormType.getWindowType(), null, mapObjects.size() == 1 ? mapObjects.singleValue() : null);
    }
}

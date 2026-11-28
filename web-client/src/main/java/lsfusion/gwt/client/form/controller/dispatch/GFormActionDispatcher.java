package lsfusion.gwt.client.form.controller.dispatch;

import com.google.gwt.core.client.JavaScriptObject;
import lsfusion.gwt.client.action.*;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.view.EventHandler;
import lsfusion.gwt.client.base.view.PopupOwner;
import lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher;
import lsfusion.gwt.client.controller.remote.action.RequestAsyncCallback;
import lsfusion.gwt.client.controller.remote.action.form.ServerResponseResult;
import lsfusion.gwt.client.form.classes.view.GClassDialog;
import lsfusion.gwt.client.form.controller.FormsController;
import lsfusion.gwt.client.form.controller.GController;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GContainer;
import lsfusion.gwt.client.form.design.view.GAbstractContainerView;
import lsfusion.gwt.client.form.property.PValue;
import lsfusion.gwt.client.form.property.cell.controller.CancelReason;
import lsfusion.gwt.client.form.property.cell.controller.EditContext;
import lsfusion.gwt.client.form.property.cell.controller.EndReason;
import lsfusion.gwt.client.form.property.cell.view.GUserInputResult;
import lsfusion.interop.action.ServerResponse;

public class GFormActionDispatcher extends GwtActionDispatcher {
    protected final GFormController form;

    public GFormActionDispatcher(GFormController form) {
        this.form = form;
    }

    @Override
    protected void continueServerInvocation(long requestIndex, Object actionResult, int continueIndex, RequestAsyncCallback<ServerResponseResult> callback) {
        form.continueServerInvocation(requestIndex, actionResult, continueIndex, callback);
    }

    @Override
    protected void throwInServerInvocation(long requestIndex, Throwable t, int continueIndex, RequestAsyncCallback<ServerResponseResult> callback) {
        form.throwInServerInvocation(requestIndex, t, continueIndex, callback);
    }

    @Override
    public void executeVoidAction(long requestIndex) {
        form.executeVoidAction();
    }

    @Override
    public boolean canShowDockedModal() {
        return !form.isWindow();
    }

    @Override
    protected FormsController.OpenContext getOpenContext(GFormAction action) {
        return new FormsController.OpenContext(editEventHandler != null ? editEventHandler.event : null, editContext, form, form.getFormDockableContainer(action.showFormType.isDockedModal()));
    }

    @Override
    protected FormsController getFormsController() {
        return form.getFormsController();
    }

    @Override
    protected void onServerInvocationResponse(ServerResponseResult response) {
        form.onServerInvocationResponse(response);
    }

    @Override
    protected void onServerInvocationFailed(ExceptionResult exceptionResult) {
        form.onServerInvocationFailed(exceptionResult);
    }

    @Override
    protected JavaScriptObject getOperation(long requestIndex) {
        return form.getOperation(requestIndex);
    }

    @Override
    public Object execute(GChooseClassAction action) {
        return executeAsyncResult(onResult -> {
            GClassDialog.showDialog(action.baseClass, action.defaultClass, action.concreate, chosenClass -> onResult.accept(chosenClass == null ? null : chosenClass.ID, null), getPopupOwner());
        });
    }

    @Override
    protected PopupOwner getPopupOwner() {
        return editContext != null ? editContext.getPopupOwner() : form.getPopupOwner();
    }

    @Override
    public void execute(GHideFormAction action, GActionDispatcherLookAhead lookAhead) {
        form.hideForm(getAsyncFormController(getDispatchingIndex()), lookAhead, editFormCloseReason != null ? editFormCloseReason : CancelReason.HIDE);
    }

    @Override
    public void execute(GDestroyFormAction action) {
        form.destroyForm(action.closeDelay);
    }

    @Override
    protected JavaScriptObject getController() {
        return form.controller;
    }

    @Override
    public void execute(GProcessFormChangesAction action) {
        form.applyRemoteChanges(action.formChanges);
    }

    @Override
    public void execute(GChangeColorThemeAction action) {
        super.execute(action);
        // the navigator gets its dynamic captions and images (the color theme toggle) only in responses to its own requests
        form.getFormsController().executeVoidAction(-1);
    }

    @Override
    public void execute(GAsyncGetRemoteChangesAction action) {
        form.getRemoteChanges(action.forceLocalEvents);
    }

    //todo: по идее, action должен заливать куда-то в сеть выбранный локально файл
    @Override
    public String execute(GLoadLinkAction action) {
        return null;
    }

    // editing (INPUT) functionality

    public EventHandler editEventHandler;
    public EditContext editContext; // needed for some input operations (input, update edit value)

    public EndReason editFormCloseReason;

    @Override
    public Object execute(GRequestUserInputAction action) {
        // an input asks for its value in the cell the change asking for it was made in; what is no such change - a view's
        // call, a key of what a React view draws, a form's event - has no cell to ask it in: the input is cancelled, as a
        // user cancels one, and the action asking for it goes on as it then would
        if (editContext == null) {
            GwtClientUtils.consoleError("an input is cancelled, as a user cancels one: there is no cell to enter it in, since what asked for it is no change made in a cell - a view's call, a key of what a React view draws, a form's event. A view gives a property's value itself, with change(value); an action takes no value from a view");
            return GUserInputResult.canceled;
        }
        return executeAsyncResult(onResult -> {
            // we'll be optimists and assume that this value will stay
            long dispatchingIndex = getDispatchingIndex();
            form.edit(action.readType, editEventHandler, action.hasOldValue, PValue.convertFileValue(action.oldValue), action.multipleInput, action.inputList, action.inputListActions,
                    (value, onExec) -> {
                        onExec.accept(dispatchingIndex);

                        onResult.accept(value, null);
                    },
                    (cancelReason) -> onResult.accept(GUserInputResult.canceled, null), editContext, ServerResponse.INPUT, null);
        });
    }

    @Override
    public void execute(GUpdateEditValueAction action) {
        if(editContext != null) {
            form.setValue(editContext, PValue.convertFileValue(action.value));
        }
    }

    @Override
    public void execute(GControllerResultAction action) {
        form.controllerCallbackResult(getDispatchingIndex(), GController.getResult(action));
    }

    @Override
    public void execute(GControllerExceptionAction action) {
        form.controllerCallbackException(getDispatchingIndex(), action.message, action.cancelled);
    }

    @Override
    public GScreenShotResult execute(GScreenShotAction action) {
        if (action.containerSID == null)
            return super.execute(action);

        GContainer container = form.getForm().mainContainer.findContainerBySID(action.containerSID);
        if (container == null)
            throw new RuntimeException("SCREENSHOT: container '" + action.containerSID + "' not found in current form");
        GAbstractContainerView containerView = form.getFormLayout().getContainerView(container);
        if (containerView == null || containerView.getView() == null)
            throw new RuntimeException("SCREENSHOT: container '" + action.containerSID + "' has no rendered view");

        return screenShotElement(action.html, containerView.getView().getElement());
    }
}

package lsfusion.gwt.client.form.controller;

import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.dom.client.NativeEvent;
import com.google.gwt.event.dom.client.ClickHandler;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.ui.RootPanel;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.ClientMessages;
import lsfusion.gwt.client.GForm;
import lsfusion.gwt.client.RemoteDispatchAsync;
import lsfusion.gwt.client.action.GAction;
import lsfusion.gwt.client.action.GDestroyFormAction;
import lsfusion.gwt.client.action.GFormAction;
import lsfusion.gwt.client.action.GHideFormAction;
import lsfusion.gwt.client.base.*;
import lsfusion.gwt.client.base.result.VoidResult;
import lsfusion.gwt.client.base.view.*;
import lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher;
import lsfusion.gwt.client.controller.remote.action.RequestCountingAsyncCallback;
import lsfusion.gwt.client.controller.remote.action.form.ServerResponseResult;
import lsfusion.gwt.client.controller.remote.action.navigator.ExecuteNavigatorAction;
import lsfusion.gwt.client.controller.remote.action.navigator.NavigatorControllerExecAction;
import lsfusion.gwt.client.controller.remote.action.navigator.NavigatorRequestAction;
import lsfusion.gwt.client.controller.remote.action.navigator.NavigatorRequestCountingAction;
import lsfusion.gwt.client.controller.remote.action.navigator.VoidNavigatorAction;
import lsfusion.gwt.client.form.ContainerForm;
import lsfusion.gwt.client.form.EmbeddedForm;
import lsfusion.gwt.client.form.PopupForm;
import lsfusion.gwt.client.form.design.view.GFormState;
import lsfusion.gwt.client.form.event.*;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.view.GToolbarButton;
import lsfusion.gwt.client.form.object.table.view.GToolbarView;
import lsfusion.gwt.client.form.property.async.GAsyncExecutor;
import lsfusion.gwt.client.form.property.async.GAsyncOpenForm;
import lsfusion.gwt.client.form.property.async.GPushAsyncClose;
import lsfusion.gwt.client.form.property.async.GPushAsyncActivate;
import lsfusion.gwt.client.form.property.async.GPushAsyncResult;
import lsfusion.gwt.client.form.property.cell.controller.CancelReason;
import lsfusion.gwt.client.form.property.cell.controller.EditContext;
import lsfusion.gwt.client.form.property.cell.controller.ExecContext;
import lsfusion.gwt.client.form.view.FormContainer;
import lsfusion.gwt.client.navigator.window.GAbstractWindow;
import lsfusion.gwt.client.form.view.FormDockable;
import lsfusion.gwt.client.form.view.ModalForm;
import lsfusion.gwt.client.navigator.GNavigatorElement;
import lsfusion.gwt.client.navigator.controller.GAsyncFormController;
import lsfusion.gwt.client.navigator.controller.GNavigatorController;
import lsfusion.gwt.client.navigator.controller.dispatch.GNavigatorActionDispatcher;
import lsfusion.gwt.client.navigator.view.BSMobileNavigatorView;
import lsfusion.gwt.client.navigator.window.GContainerWindowFormType;
import lsfusion.gwt.client.navigator.window.GDockedWindowFormType;
import lsfusion.gwt.client.navigator.window.GModalityShowFormType;
import lsfusion.gwt.client.navigator.window.GFormActivateType;
import lsfusion.gwt.client.navigator.window.GShowFormType;
import lsfusion.gwt.client.navigator.window.GWindowFormType;
import lsfusion.gwt.client.navigator.window.view.WindowsController;
import lsfusion.gwt.client.view.MainFrame;

import java.io.IOException;
import java.util.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import static lsfusion.gwt.client.base.GwtClientUtils.*;
import static lsfusion.gwt.client.form.event.GKeyStroke.isAltEvent;
import static lsfusion.gwt.client.form.event.GKeyStroke.isTabEvent;

public abstract class FormsController {
    private final ClientMessages messages = ClientMessages.Instance.get();

    // System.forms, and every WINDOW ... FORMS the application declared, by canonical name: each holds its own
    // forms and draws them its own way. Filled in initWindow, once the navigator has been read - System.forms
    // first, put there by the caller, then the rest in the order they were declared in, which is the order a
    // search over all of them goes in
    private FormsWindowController main;
    private final Map<String, FormsWindowController> formsWindows = new LinkedHashMap<>();
    // the tabbed view's extra tab widget, built here with its buttons - and built even when a component draws the
    // window and it is never attached: the buttons are written from here as the state behind them changes (a held
    // modifier's force mode, ALT+F11, a server maximize), and those writes cannot become one FormsView notification -
    // a component is told about the chosen edit mode and the full screen mode, but not about a force mode
    private final GToolbarView toolbarView;

    private final List<FormContainer> formContainers = new ArrayList<>();

    private final WindowsController windowsController;

    private int prevModeButton;
    private GToolbarButton editModeButton;

    private GToolbarButton fullScreenButton;
    private boolean fullScreenMode = false;
    
    private GToolbarButton mobileMenuButton;

    public WindowsController getWindowsController() {
        return windowsController;
    }

    public FormsController(WindowsController windowsController) {
        this.windowsController = windowsController;

        toolbarView = new GToolbarView();

        int editMode = windowsController.restoreEditMode();
        editModeButton = new GToolbarButton(EditMode.getImage(editMode)) {
            @Override
            public ClickHandler getClickHandler() {
                return event -> {
                    final Result<JavaScriptObject> popup = new Result<>();
                    FlexPanel panel = new FlexPanel(true);
                    GwtClientUtils.addClassName(panel.getElement(), "btn-toolbar");
                    EditMode[] buttons = EditMode.values();
                    for(int i = 0; i < buttons.length; i++) {
                        int index = i;
                        panel.add(new GToolbarButton(EditMode.getImage(buttons[i].getIndex())) {
                            @Override
                            public ClickHandler getClickHandler() {
                                return event -> {
                                    setEditMode(buttons[index]);
                                    GwtClientUtils.hideAndDestroyTippyPopup(popup.result);
                                };
                            }
                        });
                    }

                    popup.result = GwtClientUtils.showTippyPopup(editModeButton, panel);
                };
            }
        };
        updateEditMode(EditMode.getMode(editMode), null);

        toolbarView.addComponent(editModeButton);

        if (!MainFrame.mobile) {
            fullScreenButton = new GToolbarButton(StaticImage.MAXIMIZE) {
                @Override
                public ClickHandler getClickHandler() {
                    return event -> switchFullScreenMode();
                }
            };
            toolbarView.addComponent(fullScreenButton);
            updateFullScreenButton();
        } else {
            mobileMenuButton = new GToolbarButton(StaticImage.HAMBURGER) {
                @Override
                public ClickHandler getClickHandler() {
                    return event -> MainFrame.openNavigatorMenu();
                }

                @Override
                protected boolean ignoreFocusLastBlurredElement() {
                    //there is some bug with focusLastBlurredElement in bootstrap theme
                    //after showing menu resize event is called, this event causes hiding menu
                    //so we disable focusLastBlurredElement for bootstrap mobile menu button
                    return MainFrame.useBootstrap;
                }
            };
            mobileMenuButton.getElement().setAttribute("data-bs-toggle", "offcanvas");
            mobileMenuButton.getElement().setAttribute("data-bs-target", "#" + BSMobileNavigatorView.OFFCANVAS_ID);
            toolbarView.addComponent(mobileMenuButton);
        }

        initEditModeTimer();
    }

    private GNavigatorController navigatorController;
    public GNavigatorController getNavigatorController() {
        return navigatorController;
    }
    public void setNavigatorController(GNavigatorController navigatorController) {
        this.navigatorController = navigatorController;
    }

    private final ArrayList<GBindingEvent> bindingEvents = new ArrayList<>();
    private final ArrayList<GFormController.Binding> bindings = new ArrayList<>();

    public void addBindings(GNavigatorElement element, ArrayList<GInputBindingEvent> inputBindingEvents) {
        for(GInputBindingEvent inputBindingEvent : inputBindingEvents) {
            bindingEvents.add(new GBindingEvent(event -> inputBindingEvent.inputEvent.isEvent(event), new GBindingEnv()));
            bindings.add(new GFormController.Binding(null) {
                @Override
                public boolean showing() {
                    return true;
                }
                @Override
                public void exec(Event event) {
                    executeNavigatorAction(element, event, true);
                }
            });
        }
    }

    public void processBinding(EventHandler handler) {
        ProcessBinding.processBinding(handler, false, false, false, bindingEvents, bindings,
                eventTarget -> null,
                (binding, preview) -> true, binding -> true, binding -> true, (bindingEvent, groupObject, equalGroup) -> true,
                (binding, event) -> true, (binding, showing) -> true, (binding, isMouse, panel) -> true,
                (binding, isMouse, isCell) -> true, () -> {});
    }

    public void onServerInvocationResponse(ServerResponseResult response, GAsyncFormController asyncFormController) {
        onServerInvocation(asyncFormController,
                () -> Arrays.stream(response.actions).noneMatch(a -> a instanceof GFormAction),
                () -> Arrays.stream(response.actions).noneMatch(a -> a instanceof GHideFormAction));
    }

    public void onServerInvocationFailed(GAsyncFormController asyncFormController) {
        onServerInvocation(asyncFormController, () -> true, () -> true);
    }

    public void onServerInvocation(GAsyncFormController asyncFormController,
                                   Supplier<Boolean> checkOpenForm, Supplier<Boolean> checkHideForm) {
        if (asyncFormController.onServerInvocationOpenResponse()) {
            if (checkOpenForm.get()) {
                hideAsyncForm(asyncFormController.removeAsyncForm());
            }
        }
        if (asyncFormController.onServerInvocationCloseResponse()) {
            if (checkHideForm.get()) {
                Pair<FormDockable, Integer> asyncClosedForm = asyncFormController.removeAsyncClosedForm();
                asyncClosedForm.first.showDockable(asyncClosedForm.second);
            }
        }
    }

    public void checkEditModeEvents(NativeEvent event) {
        Boolean ctrlKey = eventGetCtrlKey(event);
        Boolean shiftKey = eventGetShiftKey(event);
        Boolean altKey = eventGetAltKey(event);
        boolean tab = isTabEvent(event);
        if(ctrlKey != null) {
            boolean onlyCtrl = ctrlKey && (shiftKey == null || !shiftKey) && (altKey == null || !altKey);
            pressedCtrl = onlyCtrl;
            if (onlyCtrl && !isLinkMode())
                setForceEditMode(EditMode.LINK);
            if (!onlyCtrl && isForceLinkMode())
                removeForceEditMode();
        }
        if(shiftKey != null) {
            boolean onlyShift = shiftKey && (ctrlKey == null || !ctrlKey) && (altKey == null || !altKey) && !tab;
            pressedShift = onlyShift;
            if (onlyShift && !isGroupChangeMode())
                setForceEditMode(EditMode.GROUPCHANGE);
            if (!onlyShift && isForceGroupChangeMode())
                removeForceEditMode();
        }
        if (altKey != null) {
            boolean onlyAlt = altKey && (ctrlKey == null || !ctrlKey) && (shiftKey == null || !shiftKey);
            pressedAlt = true;
            if (onlyAlt && !isDialogMode())
                setForceEditMode(EditMode.DIALOG);
            if (!onlyAlt && isForceDialogMode())
                removeForceEditMode();

            if(isAltEvent(event)) // we want to prevent moving focus in the browser to the menu bar
                event.preventDefault();
        }
    }

    // we need native method and not getCtrlKey, since some events (for example focus) have ctrlKey undefined and in this case we want to ignore them
    private native Boolean eventGetCtrlKey(NativeEvent evt) /*-{
        return evt.ctrlKey;
    }-*/;

    private native Boolean eventGetShiftKey(NativeEvent evt) /*-{
        return evt.shiftKey;
    }-*/;

    private native Boolean eventGetAltKey(NativeEvent evt) /*-{
        return evt.altKey;
    }-*/;

    private static EditMode editMode;
    private static EditMode prevEditMode;
    private static EditMode forceEditMode;

    private static boolean isForceLinkMode() {
        return forceEditMode == EditMode.LINK;
    }
    public static boolean isLinkMode() {
        return editMode == EditMode.LINK;
    }

    private static boolean isForceDialogMode() {
        return forceEditMode == EditMode.DIALOG;
    }
    public static boolean isDialogMode() {
        return editMode == EditMode.DIALOG;
    }

    public static boolean isForceGroupChangeMode() {
        return forceEditMode == EditMode.GROUPCHANGE;
    }
    public static boolean isGroupChangeMode() {
        return editMode == EditMode.GROUPCHANGE;
    }

    public static int getEditModeIndex() {
        return forceEditMode != null ? prevEditMode.getIndex() : editMode.getIndex();
    }

    private int selectEditModeButton(int i) {
        int prevModeButton = editMode.getIndex();
        selectEditMode(i);
        return prevModeButton;
    }

    private void setForceEditMode(EditMode mode) {
        prevEditMode = editMode;
        prevModeButton = selectEditModeButton(mode.getIndex());
        updateEditMode(mode, mode);
    }

    private void removeForceEditMode() {
        selectEditModeButton(prevModeButton);
        updateEditMode(EditMode.getMode(prevModeButton), null);
    }

    // the mode the user chose and the one stored between sessions - what the toolbar button's popup sets, and what a
    // component's own chooser sets through controller.setEditMode. The force modes go through selectEditMode instead:
    // they last while a modifier is held, so the view is not told about them
    public void setEditMode(EditMode mode) {
        selectEditMode(mode.getIndex());
        requestViewUpdate();
    }

    private void selectEditMode(int mode) {
        editModeButton.changeImage(EditMode.getImage(mode));
        updateEditMode(EditMode.getMode(mode), null);
    }

    private void updateEditMode(EditMode mode, EditMode forceMode) {
        updateForceLinkModeStyles(mode, forceMode == EditMode.LINK);
        editMode = mode;
        forceEditMode = forceMode;
        editModeButton.setTitle(mode.getTitle(messages));
    }

    private void updateForceLinkModeStyles(EditMode editMode, boolean forceLinkMode) {
        boolean linkMode = editMode == EditMode.LINK;
        if(!isForceLinkMode() && forceLinkMode) {
            scheduleLinkModeStylesTimer(() -> setLinkModeClassName(linkMode));
        } else {
            cancelLinkModeStylesTimer();
            setLinkModeClassName(linkMode);
        }
    }

    private static Timer linkModeStylesTimer;
    private static void scheduleLinkModeStylesTimer(Runnable setLinkModeStyles) {
        if(linkModeStylesTimer == null) {
            linkModeStylesTimer = new Timer() {
                @Override
                public void run() {
                    setLinkModeStyles.run();
                    linkModeStylesTimer = null;
                }
            };
            linkModeStylesTimer.schedule(250);
        }
    }
    private static void cancelLinkModeStylesTimer() {
        if (linkModeStylesTimer != null) {
            linkModeStylesTimer.cancel();
            linkModeStylesTimer = null;
        }
    }

    private void setLinkModeClassName(boolean linkMode) {
        GwtClientUtils.setGlobalClassName(linkMode, "linkMode");
    }

    private static Timer editModeTimer;
    public static boolean pressedCtrl = false;
    public static boolean pressedShift = false;
    public static boolean pressedAlt = false;
    private void initEditModeTimer() {
        if(editModeTimer == null) {
            editModeTimer = new Timer() {
                @Override
                public void run() {
                    if (pressedCtrl) {
                        pressedCtrl = false;
                    } else if(pressedShift) {
                        pressedShift = false;
                    } else if(pressedAlt) {
                        pressedAlt = false;
                    } else {
                        // the key-up was lost (a focus change, another window), so the force mode is dropped here.
                        // removeForceEditMode restores the CHOSEN mode, image and title together - resetting to DEFAULT
                        // after it would leave the button showing the chosen mode while editing behaved as default
                        if (isForceLinkMode() || isForceDialogMode() || isForceGroupChangeMode())
                            removeForceEditMode();
                    }
                }
            };
            editModeTimer.scheduleRepeating(500); //delta between first and second events ~500ms, between next ~30ms
        }
    }

    public void updateFullScreenButton(){
        fullScreenButton.setTitle(fullScreenMode ? messages.fullScreenModeDisable() : messages.fullScreenModeEnable() + " (ALT+F11)");
        fullScreenButton.changeImage(fullScreenMode ? StaticImage.MINIMIZE : StaticImage.MAXIMIZE);
    }

    public void switchFullScreenMode() {
        setFullScreenMode(!fullScreenMode);
    }

    public boolean isFullScreenMode() {
        return fullScreenMode;
    }

    public void setFullScreenMode(boolean fullScreenMode) {
        if (fullScreenMode != this.fullScreenMode) {
            windowsController.setFullScreenMode(fullScreenMode);
            this.fullScreenMode = fullScreenMode;
            updateFullScreenButton();
            requestViewUpdate();
        }
    }

    // the windows are only known once the navigator has been read, which is after this controller is built - and no
    // form can be open before that, so the views are made here rather than in the constructor. System.forms is the
    // main one and carries the platform's toolbar; an application's own window is drawn where its POSITION puts it.
    // Returns what draws the window
    public Widget initWindow(GAbstractWindow window) {
        boolean main = window.isSystemForms();
        FormsWindowController formsWindow = new FormsWindowController(this, window, main, main ? toolbarView : null);
        formsWindows.put(window.canonicalName, formsWindow);
        if (main)
            this.main = formsWindow;
        return formsWindow.getView();
    }

    // the window a form goes to: the one the open names, or System.forms. There are two ways to reach System.forms
    // and only one of them is a fallback: a type that is not docked names no window at all - a float, an editor - and
    // a NAME no window answers to, which is the mobile web layout and only it, the one client that does not build the
    // application's windows. HIDE WINDOW is not one of the two: it stops a window being drawn and leaves it here
    public FormsWindowController getFormsWindow(GWindowFormType windowType) {
        return windowType instanceof GDockedWindowFormType ? getFormsWindow(((GDockedWindowFormType) windowType).window) : main;
    }

    public FormsWindowController getFormsWindow(FormDockable dockable) {
        return getFormsWindow(dockable.getWindowType());
    }

    public void initRoot() {
        GFormController.initKeyEventHandler(RootPanel.get(), this, () -> {
            FormContainer currentForm = MainFrame.getCurrentForm();
            if(currentForm != null)
                return currentForm.getForm();
            return null;
        });
    }

    public Widget getView() {
        return main.getView();
    }

    public static class OpenContext {
        public final Event editEvent;
        public final EditContext editContext;
        public final GFormController formController;
        public final FormDockable contextFormDockable;

        public OpenContext(Event editEvent, EditContext editContext, GFormController formController, FormDockable contextFormDockable) {
            this.editEvent = editEvent;
            this.editContext = editContext;
            this.formController = formController;
            this.contextFormDockable = contextFormDockable;
        }
    }

    public FormContainer openForm(GAsyncFormController asyncFormController, GForm form, GShowFormType showFormType, GFormActivateType activateType, boolean syncType, String formId, OpenContext context, boolean canShowDockedModal, Consumer<Throwable> onResult) {
        if (showFormType.isDockedModal() && !canShowDockedModal) {
            showFormType = GModalityShowFormType.MODAL;
        }

        FormContainer formContainer = asyncFormController.removeAsyncForm();
        boolean asyncOpened = formContainer != null;

        FormDockable contextFormDockable = context.contextFormDockable;
        GFormController formController = context.formController;

        // if form is async opened with different type - close it
        GWindowFormType windowType = showFormType.getWindowType();
        if(asyncOpened && !formContainer.isOfType(windowType, syncType) && !formContainer.isAsyncHidden()) {
            hideAsyncForm(formContainer);
            asyncOpened = false;
        }

        if (!asyncOpened) {
            asyncFormController.cancelScheduledOpening();
            formContainer = createFormContainer(windowType, false, syncType, -1, form.canonicalName, context.editEvent, context.editContext, formController);
        }

        int dispatchPriority = (formController != null ? formController.getDispatchPriority() : 0);
        if(showFormType.isWindow()) {
            assert showFormType.isModal();
            // we'll increase the priority for the cascade window forms, because they can block ui (and more important)
            // and we'll prioritize less requestIndexes calls (see ModalForm show order)
            dispatchPriority += RemoteDispatchAsync.windowDeepStep -
                    (int)asyncFormController.getEditRequestIndex() * RemoteDispatchAsync.requestIndexDeepStep;
        }

        boolean isDialog = showFormType.isDialog();

        // the window may already hold this very form, and then this open shows the one it holds instead. Asked here,
        // where the form has arrived, and not only before the open was sent: the answer is only as good as the moment
        // it was given, and two opens that cross are both told the form is not open. The container this open put in
        // the window while it waited is not an answer to itself
        FormDockable duplicateForm = getDuplicateForm(windowType, form.canonicalName, formId, activateType, formContainer);
        if (duplicateForm != null) {
            // the form is built and registered on the server whatever the client does with it, so the one that is not
            // going to be shown is closed here - by the container it would have had, which takes a placeholder out of
            // the window on its way. A placeholder the user has already closed is out of the window, and hiding it
            // again would take out whatever now stands where it stood
            if (asyncOpened && !formContainer.isAsyncHidden())
                formContainer.closePressed(CancelReason.HIDE);
            formContainer.closeOnArrival(this, form, isDialog, dispatchPriority, formId);

            setCurrentForm(duplicateForm);
            return null;
        }

        if (contextFormDockable != null) {
            contextFormDockable.block();
            contextFormDockable.setBlockingForm((FormDockable) formContainer);
            getFormsWindow(contextFormDockable).formsChanged(); // the mask is a projected state, so a component view has to be told the transition happened
        }

        FormContainer fFormContainer = formContainer; GShowFormType fShowFormType = showFormType; int fDispatchPriority = dispatchPriority;
        Result<WindowHiddenHandler> recursionHiddenHandler = new Result<>();
        WindowHiddenHandler hiddenHandler = (lookAhead, hideAsyncFormController, editFormCloseReason) -> {
            // checking if there is other form opening -> using the same container
            GForm recreateForm = null;
            GAction action;
            while((action = lookAhead.next()) != null) {
                if(action instanceof GDestroyFormAction)
                    continue;
                if(action instanceof GFormAction) {
                    GFormAction formAction = (GFormAction) action;
                    GShowFormType newShowFormType = formAction.showFormType;

                    if (newShowFormType.isDockedModal() && !canShowDockedModal) {
                        newShowFormType = GModalityShowFormType.MODAL;
                    }

                    // the same form open type - unless it is an ACTIVATE open of a form the window already holds:
                    // that one is answered by the form held, and ordinary dispatch below is what finds it
                    if(newShowFormType.equals(fShowFormType) && formAction.syncType == syncType && GwtClientUtils.nullEquals(formAction.formId, formId)
                            && getDuplicateForm(newShowFormType.getWindowType(), formAction.form.canonicalName, formId, formAction.activateType, fFormContainer) == null) {
                        recreateForm = formAction.form;
                        lookAhead.drop();
                    }
                }

                break;
            }
            if(recreateForm != null) {
                fFormContainer.initForm(FormsController.this, recursionHiddenHandler.result, recreateForm, isDialog, fDispatchPriority, formId); // the container is reused, but a NEW form arrived in it

                if(fFormContainer instanceof ModalForm) // it's a hack but for now it's the best place
                    ((ModalForm)fFormContainer).initPreferredSize();
                else if(fFormContainer instanceof PopupForm)
                    ((PopupForm)fFormContainer).updatePosition();
                return;
            }

            // closing container
            Pair<FormDockable, Integer> asyncClosedForm = hideAsyncFormController.removeAsyncClosedForm();
            if(asyncClosedForm == null)
                fFormContainer.queryHide(editFormCloseReason);
            removeFormContainer(fFormContainer);

            // the form is gone for good, so a docked-modal child of ITS OWN stops blocking an opener there no longer
            // is - the flag is what keeps an arrival from displacing that child, and nothing else would ever clear it,
            // since the pair is unwound by the CHILD's handler below. Only here, where the server has confirmed the
            // close: an optimistic hide can still be refused, and the same opener comes back
            if (fFormContainer instanceof FormDockable)
                ((FormDockable) fFormContainer).setBlockingForm(null);

            if (contextFormDockable != null) {
                contextFormDockable.setBlockingForm(null);
                contextFormDockable.unblock();
                getFormsWindow(contextFormDockable).formsChanged();
            }

            // back to the form this one was opened from - if its window still holds it. CLOSE FORM can close a form
            // while a docked-modal child of its own is open, and then there is nobody to go back to; an optimistic
            // close takes one out of its window too, until the server answers - and it comes back, masked, if the
            // close is refused. Either way the window picks what it draws instead. The opener is unblocked above
            // in every case: the flag is about the pair, not about where the form is
            if (contextFormDockable != null && getFormsWindow(contextFormDockable).indexOf(contextFormDockable) >= 0)
                setCurrentForm(contextFormDockable);
            else if (fFormContainer instanceof FormDockable)
                getFormsWindow((FormDockable) fFormContainer).ensureCurrentForm();

            onResult.accept(null);
        };
        recursionHiddenHandler.set(hiddenHandler);

        formContainer.initForm(this, hiddenHandler, form, isDialog, dispatchPriority, formId);

        if(asyncOpened)
            formContainer.onAsyncInitialized();
        else
            formContainer.show(asyncFormController);

        return formContainer;
    }

    private FormContainer createFormContainer(GWindowFormType windowType, boolean async, boolean syncType, long editRequestIndex, String formCanonicalName, Event editEvent, EditContext editContext, GFormController formController) {
        FormContainer formContainer;
        if(windowType instanceof GContainerWindowFormType) {
            formContainer = new ContainerForm(this, formController, async, editEvent, ((GContainerWindowFormType) windowType));
        } else if(windowType.isFloat()) {
            formContainer =  new ModalForm(this, formController, async, syncType, editEvent, editContext != null ? editContext.getPopupOwner() : (formController != null ? formController.getPopupOwner() : PopupOwner.GLOBAL));
        } else if(windowType.isDocked()) {
            formContainer =  new FormDockable(this, formController, formCanonicalName, async, editEvent, windowType);
        } else if(windowType.isEmbedded()) {
            formContainer =  new EmbeddedForm(this, formController, editRequestIndex, async, editEvent, editContext);
        } else if(windowType.isPopup()) {
            formContainer =  new PopupForm(this, formController, editRequestIndex, async, editEvent, editContext);
        } else {
            throw new UnsupportedOperationException();
        }

        formContainers.add(formContainer);

        return formContainer;
    }

    // the placeholder of an open no form is going to arrive in: the answer brought none, or one of another window or sync
    // type, which gets a container of its own. A container leaves formContainers as its form is hidden, and no form will
    // ever be hidden in this one
    private void hideAsyncForm(FormContainer formContainer) {
        formContainer.queryHide(CancelReason.HIDE);
        removeFormContainer(formContainer);
    }

    public GPushAsyncActivate reuseOpenForm(GAsyncOpenForm openForm, NativeEvent editEvent) {
        if (openForm.canonicalName == null || openForm.modal || !(openForm.type instanceof GDockedWindowFormType)
                || (editEvent != null && editEvent.getCtrlKey() && openForm.activateType == GFormActivateType.USER))
            return null;

        FormDockable duplicateForm = getDuplicateForm(openForm.type, openForm.canonicalName, openForm.formId, openForm.activateType, null);
        if (duplicateForm == null)
            return null;

        setCurrentForm(duplicateForm);
        return new GPushAsyncActivate();
    }

    public void asyncOpenForm(GAsyncFormController asyncFormController, GAsyncOpenForm openForm, Event editEvent, EditContext editContext, ExecContext execContext, GFormController formController) {
        GWindowFormType windowType = openForm.getWindowType(asyncFormController.canShowDockedModal());
        FormDockable duplicateForm = getDuplicateForm(windowType, openForm.canonicalName, openForm.formId, openForm.activateType, null);
        if (duplicateForm == null) {
            Scheduler.ScheduledCommand runOpenForm = () -> {
                // waited for or not as the open is (modal), since the form arrives in this window: a floating form not
                // waited for has no backdrop
                FormContainer formContainer = createFormContainer(windowType, true, openForm.modal, asyncFormController.getEditRequestIndex(), openForm.canonicalName, editEvent, editContext, formController);

                formContainer.requestedCaption = openForm.caption;

                Widget captionWidget = formContainer.getCaptionWidget();
                if(captionWidget != null)
                    BaseImage.initImageText(captionWidget, openForm.caption, openForm.appImage, ImageHtmlOrTextType.FORM);

                formContainer.setContentLoading(asyncFormController);
                formContainer.show(asyncFormController);
                asyncFormController.putAsyncForm(formContainer);
            };
            // this types because for them size is unknown, so there'll be blinking
            if(isAutoSized(execContext, windowType)) // execContext (always non-null); editContext is null on the controller path
                asyncFormController.scheduleOpen(() -> {
                    if(formController == null || formController.isVisible()) // form can be hidden before the task will be executed
                        runOpenForm.execute();
                });
            else
                runOpenForm.execute();
        }
    }

    public void asyncCloseForm(GAsyncExecutor asyncExecutor, FormContainer formContainer) {
        asyncCloseForm(asyncExecutor.execute(new GPushAsyncClose()), formContainer);
    }

    // a docked form taken out of its window as its close is asked, put back if the server refuses it (onServerInvocation)
    // - once: a close asked again before the server's answer, by a view's call - one its unmounting makes as well, while
    // the form is being taken out -, finds the form out already (FormDockable.isRemoved), and the server's taking that
    // close hides the form as it hides any form it closes
    public void asyncCloseForm(GAsyncFormController asyncFormController, FormContainer formContainer) {
        if(formContainer instanceof FormDockable && !((FormDockable) formContainer).isRemoved()) {
            asyncFormController.putAsyncClosedForm(new Pair<>((FormDockable) formContainer, getFormsWindow((FormDockable) formContainer).indexOf((FormDockable) formContainer)));
            formContainer.queryHide(CancelReason.HIDE);
        }
    }

    private boolean isAutoSized(ExecContext execContext, GWindowFormType windowType) {
        return (windowType.isEmbedded() && execContext.getProperty().hasAutoSize())  || windowType instanceof GContainerWindowFormType || windowType.isPopup() || windowType.isFloat();
    }

    // a duplicate is looked for in the window the form would open in - after the fallback, so that on the mobile layout,
    // where every docked form goes to System.forms, it is that window's forms that are checked. The two kinds of
    // activation differ in one thing only: ACTIVATE is the application's invariant, ACTIVATE USER is the user's
    // preference, so their setting gates it - and in the desktop client Ctrl cancels it for that one open.
    // A form on its way is not a duplicate: the label is the form's own, so a container without one could only be
    // matched by an address that names no label - and answering with it would hand back a form nobody has yet
    private FormDockable getDuplicateForm(GWindowFormType windowType, String canonicalName, String formId, GFormActivateType activateType, FormContainer asking) {
        if(activateType == GFormActivateType.FIXED || (activateType == GFormActivateType.USER && MainFrame.forbidDuplicateForms))
            for (FormDockable dockable : getFormsWindow(windowType).getForms())
                if (dockable != asking && matches(dockable, null, canonicalName) && hasFormId(dockable, formId))
                    return dockable;
        return null;
    }

    // something the forms view shows from its projection changed - a caption, an image, the blocked state.
    // Applying one set of remote changes can touch several of them, and a component view rebuilds its whole
    // projection each time, so the requests are collapsed into one pass
    private boolean viewUpdateRequested;
    public void requestViewUpdate() {
        if (viewUpdateRequested)
            return;

        viewUpdateRequested = true;
        Scheduler.get().scheduleFinally(() -> {
            viewUpdateRequested = false;
            for (FormsWindowController window : formsWindows.values())
                window.formsChanged();
        });
    }

    public void setCurrentForm(FormDockable dockable) {
        getFormsWindow(dockable).setCurrentForm(dockable);
    }

    // ACTIVATE FORM: the first form the address names becomes the current one. A miss is not an error - the form the
    // application means may have been closed by the user a moment ago, which is ordinary interaction, not a failure
    public void activateForm(String formCanonicalName, String formId, String windowCanonicalName) {
        for (FormContainer formContainer : findForms(formId, formCanonicalName, windowCanonicalName))
            if (formContainer instanceof FormDockable) { // only a form a forms window holds has a "make it current"
                setCurrentForm((FormDockable) formContainer);
                return;
            }
    }

    // CLOSE FORM: every form the address names, each through the ordinary close - which is a request, so a form with
    // unsaved changes asks the user and may stay. That is why nothing is dropped from formContainers here: a container
    // leaves that list when the form is actually hidden, and dropping it on the request alone put a form that refused
    // to close out of reach of the next CLOSE FORM
    public void closeForms(String formId, String formCanonicalName, String windowCanonicalName) {
        for (FormContainer formContainer : findForms(formId, formCanonicalName, windowCanonicalName))
            formContainer.closePressed();
    }

    // the one question every form-addressing statement asks - ACTIVATE FORM, CLOSE FORM, and a SHOW that reuses:
    // which open forms does ['label' =] [form] [WINDOW window] name? A part that is absent does not narrow it.
    // The forms windows come first, System.forms first among them, which is the order ACTIVATE has always resolved
    // in; then what no forms window holds - a float, a popup, an in-place editor, a form whose window has not taken
    // it yet - which CLOSE FORM has always reached, and which naming a window excludes by definition
    public List<FormContainer> findForms(String formId, String formCanonicalName, String windowCanonicalName) {
        List<FormContainer> found = new ArrayList<>();

        FormsWindowController addressed = windowCanonicalName != null ? getFormsWindow(windowCanonicalName) : null;
        for (FormsWindowController window : formsWindows.values())
            if (addressed == null || window == addressed)
                for (FormDockable dockable : window.getForms())
                    if (matches(dockable, formId, formCanonicalName))
                        found.add(dockable);

        if (addressed == null)
            for (FormContainer formContainer : formContainers)
                // the dockables are in that list too, and the window loop above has already taken the ones that are
                // still in a window. One that is NOT is on its way out - an optimistic close took it out of its
                // window and the list keeps it only until the server confirms - and a form that is leaving is not
                // one an address should reach
                if (!(formContainer instanceof FormDockable) && matches(formContainer, formId, formCanonicalName))
                    found.add(formContainer);

        return found;
    }

    // THE OPEN FORMS as the navigator's state lists them (GNavigatorActionDispatcher.getState), in the order an address
    // finds them in (findForms): each form by its address (GFormState.writeAddress), whether it is the current one - the
    // form the user is in, none under a modal popup -, and whether a docked modal form opened from it masks it
    // (FormDockable.hasBlockingForm); a form that has not arrived by the caption the request that opened it carried, and
    // its name where its window knows it (a docked one), `loading` - no session to call yet
    public JavaScriptObject getFormsState() {
        FormContainer currentForm = MainFrame.getCurrentForm();
        JavaScriptObject forms = emptyArray();
        for (FormContainer formContainer : findForms(null, null, null)) {
            JavaScriptObject entry = newObject();
            GFormController form = formContainer.getForm();
            if (form != null)
                GFormState.writeAddress(entry, form);
            else {
                setField(entry, "name", getCanonicalName(formContainer));
                setField(entry, "caption", formContainer.requestedCaption);
                setField(entry, "loading", true);
            }
            setFlag(entry, "current", formContainer == currentForm);
            setFlag(entry, "blocked", formContainer instanceof FormDockable && ((FormDockable) formContainer).hasBlockingForm());
            push(forms, entry);
        }
        return forms;
    }

    // the ONE open form an address names, for a script an agent of the browser runs in it (WebMCP). ACTIVATE FORM takes
    // the first of several, but a script that may change a form's data is not run in a form picked by order. The window
    // is compared by the name the form carries: findForms takes a window it does not know for the main one, which suits
    // a statement the server has checked, and not a name an agent gives. A form that has not arrived has no session yet
    public GFormController findForm(String formId, String formCanonicalName, String windowCanonicalName) {
        GFormController found = null;
        int count = 0;
        for (FormContainer formContainer : findForms(formId, formCanonicalName, null)) {
            GFormController form = formContainer.getForm();
            if (form != null && (windowCanonicalName == null || windowCanonicalName.equals(formContainer.getDockedWindow()))) {
                found = form;
                count++;
            }
        }
        if (count != 1)
            throw GwtClientUtils.refusal(count == 0 ? "no open form" : count + " open forms");
        return found;
    }

    // the label a form carries, compared exactly: an open asking about the form it is ABOUT to create means, with no
    // label, the form opened without one. A form that has not arrived carries none to compare
    private boolean hasFormId(FormContainer formContainer, String formId) {
        return formContainer.getForm() != null && GwtClientUtils.nullEquals(formId, formContainer.getForm().formId);
    }

    private boolean matches(FormContainer formContainer, String formId, String formCanonicalName) {
        GFormController form = formContainer.getForm();

        // the label is the form's, so a form that has not arrived yet carries none, and an address that names one
        // cannot mean it. The label '' names the forms opened with none
        if (formId != null && (form == null || !formId.equals(form.formId != null ? form.formId : "")))
            return false;

        if (formCanonicalName == null)
            return true;

        // WHICH form it is, on the other hand, is known before it arrives: an async open puts a placeholder in the
        // window knowing what it is waiting for, and ACTIVATE FORM has always reached it. Once the form is there it
        // is the one to ask, since the container can be reused for another form
        return formCanonicalName.equals(getCanonicalName(formContainer));
    }
    private static String getCanonicalName(FormContainer formContainer) {
        GFormController form = formContainer.getForm();
        return form != null ? form.getForm().canonicalName
                : (formContainer instanceof FormDockable ? ((FormDockable) formContainer).getCanonicalName() : null);
    }

    // the window a name means, after the fallback: a client that draws System.forms alone holds there the forms
    // every other window would have held, so naming one of those has to reach them rather than find nothing
    public FormsWindowController getFormsWindow(String windowCanonicalName) {
        FormsWindowController window = formsWindows.get(windowCanonicalName);
        return window != null ? window : main;
    }

    public void addDockable(FormDockable dockable, Integer index) {
        getFormsWindow(dockable).addDockable(dockable, index);
    }

    public void removeDockable(FormDockable dockable) {
        getFormsWindow(dockable).removeDockable(dockable);

        // the window the form left picked its own next current form; if it had none, a form still shown in ANOTHER
        // window takes the keyboard
        focusShownForm();
    }

    // the keyboard-current form left and handed the keyboard to nobody: a form a window shows takes it - System.forms
    // first - rather than nothing while forms are visible.
    // The form itself, not what getCurrentForm answers: that reads as "none" while a modal popup is up, and a form
    // closed under one - a displaced form's clock, a CLOSE FORM - would have pulled the keyboard out of the popup and
    // into a form nobody touched
    public void focusShownForm() {
        if (MainFrame.getAssertCurrentForm() == null && !MainFrame.isModalPopup())
            for (FormsWindowController window : formsWindows.values())
                if (window.focusCurrent())
                    break;
    }

    // the forms in System.forms: what the startup's "is anything open" check means
    public int getFormsCount() {
        return main.getFormsCount();
    }

    public void resetWindowsLayout() {
        setFullScreenMode(false);
        windowsController.resetLayout();
        // the declared visibility is back, a navigator window with nothing to draw shown with it: the navigator hides it
        // again, as it does at the start, rather than leaving it empty until its next update - the desktop client's reset
        // updates it too
        navigatorController.update();
    }

    public abstract <T extends net.customware.gwt.dispatch.shared.Result> long syncDispatch(final NavigatorRequestAction<T> action, RequestCountingAsyncCallback<T> callback);

    public abstract long asyncDispatch(final ExecuteNavigatorAction action, RequestCountingAsyncCallback<ServerResponseResult> callback);

    public abstract GNavigatorActionDispatcher getDispatcher();

    public class ServerResponseCallback extends GwtActionDispatcher.ServerResponseCallback {

        @Override
        protected GwtActionDispatcher getDispatcher() {
            return FormsController.this.getDispatcher();
        }

        public ServerResponseCallback(boolean disableForbidDuplicate) {
            super(disableForbidDuplicate);
        }
    }

    // a call of an action by its name the client makes itself : through the navigator's controller, as JS code makes one,
    // but sync
    public void executeAction(String actionName, Runnable onRequestFinished) {
        syncDispatch(new NavigatorControllerExecAction(actionName, new ArrayList<>(), null), new ServerResponseCallback(false) {
            @Override
            protected Runnable getOnRequestFinished() {
                return onRequestFinished;
            }
        });
    }
    // there is no event when the element is activated from code rather than by a click, and then no modifier is held
    public void executeNavigatorAction(GNavigatorElement element, NativeEvent event, boolean sync) {
        Function<GPushAsyncResult, Long> execute = push -> executeNavigatorAction(element.canonicalName, event != null && event.getCtrlKey(), sync, 1, push);
        if (element.asyncExec != null)
            element.asyncExec.exec(this, null, null, event instanceof Event ? (Event) event : null, new GAsyncExecutor(getDispatcher(), execute, sync));
        else
            execute.apply(null);
    }
    public void executeNotificationAction(Integer id, String result, Runnable onRequestFinished) {
        FormContainer currentForm = onRequestFinished == null ? MainFrame.getCurrentForm() : null;
        GFormController form = currentForm != null ? currentForm.getForm() : null;
        String notification = id + (result != null ? ";" + result : ""); // should match RemoteNavigator.runNotification
        if (form != null) {
            try {
                form.executeNotificationAction(notification);
            } catch (IOException e) {
                GWT.log(e.getMessage());
            }
            executeVoidAction(-1);
        } else
            executeNavigatorAction(notification, false, true, 2, null);
    }
    public long executeNavigatorAction(String actionSID, boolean disableForbidDuplicate, boolean sync, int type, GPushAsyncResult pushAsyncResult) {
        ExecuteNavigatorAction navigatorAction = new ExecuteNavigatorAction(actionSID, type, pushAsyncResult);
        ServerResponseCallback callback = new ServerResponseCallback(disableForbidDuplicate);
        if(sync)
            return syncDispatch(navigatorAction, callback);
        else
            return asyncDispatch(navigatorAction, callback);
    }

    public void executeVoidAction(long waitRequestIndex) {
        syncDispatch(new VoidNavigatorAction(waitRequestIndex), new ServerResponseCallback(false));
    }
    public void executeSystemAction(NavigatorRequestCountingAction<VoidResult> systemAction) {
        syncDispatch(systemAction, new SimpleRequestCallback<VoidResult>() {
            protected void onSuccess(VoidResult result) {
            }

            @Override
            public PopupOwner getPopupOwner() {
                return PopupOwner.GLOBAL;
            }
        });
    }

    public void removeFormContainer(FormContainer formContainer) {
        formContainers.remove(formContainer);
    }
}

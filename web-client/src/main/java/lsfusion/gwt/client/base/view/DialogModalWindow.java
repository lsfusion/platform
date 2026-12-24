package lsfusion.gwt.client.base.view;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.dom.client.Element;
import com.google.gwt.dom.client.EventTarget;
import com.google.gwt.dom.client.NativeEvent;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.ui.RootPanel;
import lsfusion.gwt.client.base.BaseImage;
import lsfusion.gwt.client.base.FocusUtils;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.ImageHtmlOrTextType;
import lsfusion.gwt.client.controller.dispatch.GwtActionDispatcher;
import lsfusion.gwt.client.form.controller.WebMCP;
import lsfusion.gwt.client.form.event.GKeyStroke;
import lsfusion.gwt.client.view.MainFrame;

// twin of a PopupDialogPanel
public class DialogModalWindow extends ModalWindow {

    private static HandlerRegistration previewRegistration;

    public DialogModalWindow(String caption, boolean resizable, ModalWindowSize size) {
        this(caption, resizable, size, null);
    }

    public DialogModalWindow(String caption, boolean resizable, ModalWindowSize size, String backgroundClass) {
        super(resizable, true, size);

        this.caption = caption;

        GwtClientUtils.addClassName(getBody().getElement(), "dialog-modal-body");

        dialog.getElement().setTabIndex(-1); // to be able to move the focus to the dialog itself when there is nothing focusable inside it (isTabFocusable keeps it out of the tab order)

        if(backgroundClass !=null)
            GwtClientUtils.addClassName(body, backgroundClass);

        BaseImage.initImageText(getTitleWidget(), caption, null, ImageHtmlOrTextType.FORM);
    }

    // WHAT THE DIALOG SAYS, its caption and its text as the user reads it, and THE OPTIONS IT IS ANSWERED BY, if it is - a
    // message's, a question's -, one chosen as its button chooses it (hide). Such a dialog, shown while the client handles
    // an agent's call, is a wait of that call till it is closed (WebMCP.dialogWait, setWait); one that asks for a value (a
    // class, an input, whose wait its dispatcher gives) or asks nothing (a busy one) has no options
    private final String caption;
    public String getCaption() {
        return caption;
    }
    // ... the text without the soft hyphen the page puts into a caption's first word to wrap it (utils.js fixHyphens),
    // nor the blank lines between its blocks - a table's rows and cells too, a MESSAGE's data
    public String getText() {
        return getBody().getElement().getPropertyString("innerText").replace("\u00AD", "").replaceAll("\n\\s*", "\n").trim();
    }
    public DialogBoxHelper.OptionType[] getOptions() {
        return null;
    }
    public void hide(DialogBoxHelper.OptionType option) {
        hide();
    }
    public void setWait(JavaScriptObject wait) {
        this.wait = wait;
        closed = GwtActionDispatcher.shown(wait);
    }
    public JavaScriptObject getWait() {
        return wait;
    }
    private JavaScriptObject wait;
    private Runnable closed;

    private Element focusedElement;

    @Override
    public void show(Integer insertIndex, PopupOwner popupOwner) {
        MainFrame.closeNavigatorMenu();

        focusedElement = FocusUtils.getFocusedElement();
        MainFrame.setModalPopup(true);

        super.show(insertIndex, popupOwner);

        if (previewRegistration == null)
            previewRegistration = Event.addNativePreviewHandler(DialogModalWindow::previewNativeEvent);

        if (getOptions() != null)
            setWait(WebMCP.dialogWait(this));
    }

    private static boolean hasShownDialog() {
        RootPanel rootPanel = RootPanel.get();
        for (int i = 0, size = rootPanel.getWidgetCount(); i < size; i++)
            if (rootPanel.getWidget(i) instanceof DialogModalWindow)
                return true;
        return false;
    }

    private static void previewNativeEvent(Event.NativePreviewEvent event) {
        if (Event.ONKEYDOWN != event.getTypeInt() || event.isConsumed())
            return;

        ModalWindow topmostModal = getTopmostModal();
        if (!(topmostModal instanceof DialogModalWindow))
            return;
        DialogModalWindow topmost = (DialogModalWindow) topmostModal;

        NativeEvent nativeEvent = event.getNativeEvent();
        if (GKeyStroke.isEscapeKeyEvent(nativeEvent)) {
            GwtClientUtils.stopPropagation(nativeEvent);
            topmost.closeOnEscape();
        } else if (GKeyStroke.isPlainTabEvent(nativeEvent)) { // trap the focus in the dialog, otherwise tab would move it to the elements behind the modal
            GwtClientUtils.stopPropagation(nativeEvent);
            Element nextFocusElement = FocusUtils.getNextFocusElement(topmost.getElement(), !nativeEvent.getShiftKey(), FocusUtils.DIALOG_FOCUS_SELECTOR, true);
            if (nextFocusElement != null) {
                FocusUtils.focus(nextFocusElement, FocusUtils.Reason.FOCUSNAVIGATE);
                GwtClientUtils.scrollIntoViewNearest(nextFocusElement); // FOCUSNAVIGATE focuses with preventScroll, and the native tab scrolling is prevented above
            } else // there is nothing to focus in the dialog (for example all its buttons are still disabled), but the focus shouldn't stay behind the modal
                FocusUtils.focus(topmost.dialog.getElement(), FocusUtils.Reason.FOCUSNAVIGATE);
        } else if (GKeyStroke.isSelectAllKeyEvent(nativeEvent)) {
            EventTarget target = nativeEvent.getEventTarget();
            Element targetElement = Element.is(target) ? Element.as(target) : null;
            // select only the dialog's content instead of the whole document - but not in an input, whose native select
            // all is scoped to the input itself, as a form leaves it to the browser there (GFormController.isTextTarget)
            if (targetElement == null || targetElement == RootPanel.getBodyElement()
                    || (topmost.getElement().isOrHasChild(targetElement) && !GwtClientUtils.isInput(targetElement))) {
                GwtClientUtils.stopPropagation(nativeEvent);
                CopyPasteUtils.selectElement(topmost.getBody().getElement());
            }
        }
    }

    protected void closeOnEscape() {
    }

    @Override
    public void hide() {
        // for ResizableModalWindow this case is proceeded in ModalForm (using prevForm)
        if(focusedElement != null) {
            // only the dialog holding the keyboard gives it back, as a modal form does (ModalForm.hide): one closed under
            // another modal window - by its timeout, by an agent's answer (WebMCP) - leaves the keyboard to that window
            if(getTopmostModal() == this)
                FocusUtils.focus(focusedElement, FocusUtils.Reason.RESTOREFOCUS);
            focusedElement = null; // just in case because sometimes hide is called without show (and the same DialogModalBox is used several time)
        }

        super.hide();

        boolean anyShown = hasShownDialog();
        if (!anyShown && previewRegistration != null) {
            previewRegistration.removeHandler();
            previewRegistration = null;
        }
        MainFrame.setModalPopup(anyShown);

        if (closed != null) {
            closed.run();
            closed = null;
        }
    }
}

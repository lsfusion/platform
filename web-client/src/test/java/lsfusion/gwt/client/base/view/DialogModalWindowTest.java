package lsfusion.gwt.client.base.view;

import com.google.gwt.dom.client.Element;
import com.google.gwt.junit.client.GWTTestCase;
import com.google.gwt.user.client.ui.HTML;
import com.google.gwt.user.client.ui.RootPanel;
import lsfusion.gwt.client.base.jsni.JsniTestSupport;
import lsfusion.gwt.client.form.controller.GFormControllerTest;

// DialogModalWindow keyboard behaviour: Ctrl+A in an input or a textarea leaves the browser's own selection alone
// instead of selecting the entire dialog body.
public class DialogModalWindowTest extends GWTTestCase {
    @Override public String getModuleName() { return "lsfusion.gwt.main"; }

    @Override
    protected void gwtSetUp() {
        JsniTestSupport.installMapDelete();
        JsniTestSupport.installResizeObserver();
        JsniTestSupport.installPageSetup();
        GFormControllerTest.installPageHelpers();
    }

    @Override
    protected void gwtTearDown() {
        RootPanel root = RootPanel.get();
        for (int i = root.getWidgetCount() - 1; i >= 0; i--)
            if (root.getWidget(i) instanceof DialogModalWindow)
                ((DialogModalWindow) root.getWidget(i)).hide();
    }

    // Ctrl+A in a dialog selects the dialog's body, not the page - but not in an input, whose own text it selects (the
    // text boxes of GUserPreferencesDialog, the stack traces of ErrorDialog)
    public void testCtrlAInEditableDialogElementDoesNotSelectDialogBody() {
        DialogModalWindow dialog = new DialogModalWindow("Edit", false, DialogModalWindow.ModalWindowSize.FIT_CONTENT);
        HTML content = new HTML(
                "<span class='plain'>plain text</span>"
                + "<input type='text' class='in' value='abc'/>"
                + "<textarea class='ta'>def</textarea>");
        dialog.setBodyWidget(content);
        dialog.show(PopupOwner.GLOBAL);

        assertFalse("Ctrl+A in <input> should not be intercepted by DialogModalWindow", dispatchCtrlAPrevented(query(dialog.getElement(), ".in")));
        assertFalse("Ctrl+A in <textarea> should not be intercepted by DialogModalWindow", dispatchCtrlAPrevented(query(dialog.getElement(), ".ta")));
        assertTrue("Ctrl+A on the dialog's text should still select only the dialog body", dispatchCtrlAPrevented(query(dialog.getElement(), ".plain")));
    }

    private static native Element query(Element root, String selector) /*-{
        return root.querySelector(selector);
    }-*/;

    private static native boolean dispatchCtrlAPrevented(Element target) /*-{
        var ev = new $wnd.KeyboardEvent('keydown', { key: 'a', keyCode: 65, which: 65, ctrlKey: true, bubbles: true, cancelable: true });
        target.dispatchEvent(ev);
        return ev.defaultPrevented;
    }-*/;
}

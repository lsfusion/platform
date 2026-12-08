package lsfusion.gwt.client.form.design.view;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.dom.client.Document;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.view.FormButton;
import lsfusion.gwt.client.base.view.PopupOwner;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GContainer;

public class PopupButton extends FormButton {

    private GFormController formController;
    // the popup it opens and closes, its content given (setContent)
    private JavaScriptObject popup;
    public PopupButton(GFormController formController) {
        super(Document.get().createPushButtonElement());
        this.formController = formController;

       GwtClientUtils.addClassNames(this, "btn", "popup-panel-button");
    }

    public void setContent(GContainer container, Widget widget) {
        popup = GwtClientUtils.initTippyPopup(new PopupOwner(this), widget.getElement(), "click",
                () -> formController.setContainerCollapsed(container, true),
                () -> formController.setContainerCollapsed(container, false),
                null);
    }

    // whether the popup is open, as the form's state says (GFormState), and the popup opened or closed as a click on the
    // button does, but silently: the click's collapse (above) its caller sends itself, as it sends a caption's - what
    // expandContainer and collapseContainer do (GFormController.changeUserCollapsed)
    public boolean isOpen() {
        return GwtClientUtils.isTippyVisible(popup);
    }
    public void setOpen(boolean open) {
        if (open)
            GwtClientUtils.showTippy(popup, true);
        else // as a click away does: the focus, inside the popup once it is shown, is not taken back to the button - that
            // would blur the popup while it hides, and hide it a second time
            GwtClientUtils.hideTippy(popup, true, true);
    }
}
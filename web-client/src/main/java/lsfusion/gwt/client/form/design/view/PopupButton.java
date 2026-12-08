package lsfusion.gwt.client.form.design.view;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.dom.client.Document;
import com.google.gwt.dom.client.Element;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.view.Collapsible;
import lsfusion.gwt.client.base.view.FormButton;
import lsfusion.gwt.client.base.view.PopupOwner;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GComponent;
import lsfusion.gwt.client.form.design.GContainer;

// what collapses a popup container, as a caption collapses a container (Collapsible): its popup, with the container's
// content, opens on a click on it and closes once the user leaves it - a click away, the focus going -, or once the
// button is not shown (observeShown)
public class PopupButton extends FormButton implements Collapsible {

    private GFormController formController;
    // the popup container, and the popup it opens and closes, given with its content (setContent)
    private GContainer container;
    private JavaScriptObject popup;
    // the server's open waiting for the layout, if any (setExtCollapsed): the last one, as each answer that expands it
    // queues one of its own
    private Object opening;
    public PopupButton(GFormController formController) {
        super(Document.get().createPushButtonElement());
        this.formController = formController;

       GwtClientUtils.addClassNames(this, "btn", "popup-panel-button");
    }

    public void setContent(GContainer container, Widget widget) {
        this.container = container;
        popup = GwtClientUtils.initTippyPopup(new PopupOwner(this), widget.getElement(), "click",
                () -> changeCollapsed(true), () -> changeCollapsed(false), null);
        observeShown(getElement());
    }

    // an open popup whose button is not shown - another tab selected, a caption above collapsed, the popup it is in
    // closed, by a call or by the server - would show with no button, nothing the user does closing it: it is closed
    // as a click away closes it, the server told, its ON COLLAPSE run. The browser reports the button's size as it
    // changes, to none then. A button taken off the page - a tab SHOWIF hides, its form closed - is its owner's to hide
    // (initTippy), silently, as any popup's: the form may be gone
    private native void observeShown(Element button)/*-{
        var popupButton = this;
        new $wnd.ResizeObserver(function () {
            popupButton.@lsfusion.gwt.client.form.design.view.PopupButton::resized()();
        }).observe(button);
    }-*/;
    private void resized() {
        if (isAttached() && !isCollapsed() && !canExpand())
            GwtClientUtils.hideTippy(popup, false, true);
    }

    // the user opened or closed it - a click, a click away, its button gone -: the form sends it, and the server's open
    // waiting, if any, is done with
    private void changeCollapsed(boolean collapsed) {
        opening = null;
        formController.setContainerCollapsed(container, collapsed);
    }

    @Override
    public boolean isCollapsed() {
        return opening == null && !GwtClientUtils.isTippyVisible(popup);
    }

    @Override
    public void setCollapsed(boolean collapsed) {
        opening = null;
        if (collapsed) // as a click away does: the focus, inside the popup once it is shown, is not taken back to the
            // button - that would blur the popup while it hides, and hide it a second time
            GwtClientUtils.hideTippy(popup, true, true);
        else
            GwtClientUtils.showTippy(popup, true);
    }

    // ... and opened over the layout, so once the answer that expands it is laid out - it may select the tab its button
    // is in, show it, move it -, deferred as a property the server activates is focused (activateElements), and only if
    // the user can expand it then: else it stays closed, the server keeping it expanded. Expanded till then, it is
    // opened at once by a call or the user, no open after it, and collapsed by any collapse
    @Override
    public void setExtCollapsed(boolean collapsed) {
        if (collapsed)
            setCollapsed(true);
        else {
            Object open = opening = new Object();
            Scheduler.get().scheduleDeferred(() -> {
                if (opening == open) {
                    opening = null;
                    if (canExpand())
                        GwtClientUtils.showTippy(popup, true);
                }
            });
        }
    }

    // from its button, which the user sees - open, it would show over what is shown instead: the page shows the button
    // (what SHOWIF, React hide), and nothing it is in hides it - a tab, a caption, a popup, closed at once, though a
    // popup stays on the page for its animation
    @Override
    public boolean canExpand() {
        if (!GwtClientUtils.isShowing(this))
            return false;
        for (GComponent parent = container.getHiddenContainer(); parent != null; parent = parent.getHiddenContainer())
            if (formController.isNotShown(parent))
                return false;
        return true;
    }
}

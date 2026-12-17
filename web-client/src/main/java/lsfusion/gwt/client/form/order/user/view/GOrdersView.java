package lsfusion.gwt.client.form.order.user.view;

import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.view.FlexPanel;
import lsfusion.gwt.client.base.view.UnFocusableImageButton;
import lsfusion.gwt.client.base.view.popup.PopupMenuItemValue;
import lsfusion.gwt.client.base.view.popup.PopupMenuPanel;
import lsfusion.gwt.client.form.order.user.controller.GPlatformOrdersController;
import lsfusion.gwt.client.form.view.Column;

// the platform's orders editor: the chips keep the list's priority, a click reverses the direction and
// the cross removes that order. The menu is rebuilt when opened, from the columns the table shows then.
public final class GOrdersView extends FlexPanel {
    private final GPlatformOrdersController controller;
    private final FlexPanel orders = new FlexPanel();
    private final UnFocusableImageButton add = new UnFocusableImageButton("+", null);
    private final PopupMenuPanel menu = new PopupMenuPanel(true);

    public GOrdersView(GPlatformOrdersController controller) {
        this.controller = controller;
        GwtClientUtils.addClassNames(this, "orders", "btn-toolbar");
        add(orders);
        GwtClientUtils.addClassName(add, "orders-add");
        add.addClickHandler(event -> controller.showMenu());
        add(add);
    }
    public void clearOrders() {
        orders.clear();
    }
    public void addOrder(Column column, String caption, boolean ascending) {
        FlexPanel chip = new FlexPanel();
        GwtClientUtils.addClassNames(chip, "orders-chip", "btn-group");
        UnFocusableImageButton direction = new UnFocusableImageButton(caption + (ascending ? " ▲" : " ▼"), null);
        direction.addClickHandler(event -> controller.changeOrder(column, !ascending));
        chip.add(direction);
        UnFocusableImageButton remove = new UnFocusableImageButton("×", null);
        GwtClientUtils.addClassName(remove, "orders-remove");
        remove.addClickHandler(event -> controller.changeOrder(column, null));
        chip.add(remove);
        orders.add(chip);
    }
    public void clearMenu() {
        menu.clearItems();
    }
    public void addMenuOrder(Column column, String caption) {
        menu.addItem(new PopupMenuItemValue() {
            public String getDisplayString() {
                return caption;
            }
            public String getReplacementString() {
                return caption;
            }
        }, item -> {
            menu.hide();
            controller.addOrder(column);
        });
    }
    public void showMenu() {
        menu.setPopupPositionAndShow(add.getElement());
        menu.selectFirstItem();
    }
    // The popup is attached to the page, so hiding the editor by its own SHOWIF or with its table must close it.
    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);
        if (!visible)
            hideMenu();
    }
    public void hideMenu() {
        menu.hide();
    }
}

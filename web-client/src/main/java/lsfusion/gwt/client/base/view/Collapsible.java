package lsfusion.gwt.client.base.view;

// what collapses a container: its caption (CollapsiblePanel), its popup's button (PopupButton) - a click on it
// collapses or expands the container, which the form sends (GFormController.setContainerCollapsed)
public interface Collapsible {

    boolean isCollapsed();

    // shown collapsed or expanded as a click shows it, telling no one: the server decided it, or a call that sends it
    // itself (GFormController.changeUserCollapsed)
    void setCollapsed(boolean collapsed);

    // whether it can be expanded now, as the user can: a caption is, wherever it is - what it shows is shown with
    // what it is in
    default boolean canExpand() {
        return true;
    }
}

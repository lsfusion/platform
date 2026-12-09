package lsfusion.gwt.client.base.view;

// what collapses a container: its caption (CollapsiblePanel), its popup's button (PopupButton) - a click on it
// collapses or expands the container, which the form sends (GFormController.setContainerCollapsed)
public interface Collapsible {

    boolean isCollapsed();

    // shown collapsed or expanded as a click shows it, telling no one: a call that sends it itself
    // (GFormController.changeUserCollapsed)
    void setCollapsed(boolean collapsed);

    // shown collapsed or expanded as the server decided it, before its answer is laid out
    // (GFormController.expandCollapseContainers): a caption at once, for the layout to lay it out
    default void setExtCollapsed(boolean collapsed) {
        setCollapsed(collapsed);
    }

    // shown expanded, as the server decided it, once its answer is laid out (GFormController.expandContainers): what is
    // shown over the layout opens only then
    default void expand() {
    }

    // whether it can be expanded now, as the user can: a caption is, wherever it is - what it shows is shown with
    // what it is in
    default boolean canExpand() {
        return true;
    }
}

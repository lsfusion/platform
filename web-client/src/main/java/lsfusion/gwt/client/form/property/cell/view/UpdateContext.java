package lsfusion.gwt.client.form.property.cell.view;

import com.google.gwt.dom.client.Element;
import com.google.gwt.user.client.Event;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.AppBaseImage;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.GFont;
import lsfusion.gwt.client.form.event.GInputBindingEvent;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.property.PValue;

public interface UpdateContext {
    
    default void getAsyncValues(String value, String actionSID, AsyncCallback<GFormController.GAsyncResult> callback, int increaseValuesNeededCount) {}
    default void changeProperty(PValue result, GFormController.ChangedRenderValueSupplier renderValueSupplier) {}

    GFormController getForm();
    default boolean previewEvent(Element element, Event event) { return getForm().previewCustomEvent(event, element); }

    default Boolean isPropertyReadOnly() { return false; }

    default String getDefaultValue() { return null; }

    default boolean isTabFocusable() { return false; }

    default boolean isNavigateInput() { return false; }

    default boolean highlightDuplicateValue(PValue value) { return false; }

    boolean globalCaptionIsDrawn();

    PValue getValue();

    // the key of the cell it updates, where the cell is one a change names: a grid's, a panel's
    default GGroupObjectValue getFullKey() { return null; }

    default boolean isLoading() { return false; }

    // whether the server holds the values of the cell's property back (GPendingReader): the cell shows the value the
    // client has, which may not be current
    default boolean isPendingRead() { return false; }

    default AppBaseImage getImage() { return null; }

    // the text of an action drawn inside it, as its image is
    default String getCaption() { return null; }

    boolean isSelectedRow();
    default boolean isSelectedLink() { return isSelectedRow(); }

    default CellRenderer.ToolbarAction[] getToolbarActions() { return CellRenderer.noToolbarActions; } ;

    default GFont getFont() { return null; }

    default String getBackground() { return null; }

    default String getForeground() { return null; }

    default String getPlaceholder() { return null; }

    default String getPattern() { return null; }

    default String getRegexp() { return null; }

    default String getRegexpMessage() { return null; }

    default String getTooltip() { return null; }

    default String getValueTooltip() { return null; }

    default PValue getPropertyCustomOptions() { return null; }

    default String getGridElementClass() {
        return null;
    }

    default String getValueElementClass() {
        return null;
    }

    RendererType getRendererType();

    Widget getPopupOwnerWidget();
}

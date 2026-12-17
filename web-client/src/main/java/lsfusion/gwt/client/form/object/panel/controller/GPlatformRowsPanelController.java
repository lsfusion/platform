package lsfusion.gwt.client.form.object.panel.controller;

import com.google.gwt.dom.client.Element;
import com.google.gwt.user.client.ui.Widget;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.view.AttachPanels;
import lsfusion.gwt.client.base.view.PlacedViews;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.design.view.ComponentViewWidget;
import lsfusion.gwt.client.form.design.view.GReactFormData;
import lsfusion.gwt.client.form.design.view.flex.FlexTabbedPanel;
import lsfusion.gwt.client.form.object.GGroupObject;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.property.GPropertyDraw;
import lsfusion.gwt.client.form.property.panel.view.PanelRenderer;

import java.util.ArrayList;

// a panel controller whose keys are ROWS: it draws a group's platform-drawn GRID properties once per row of that group
// - the form's GPlatformFormPanelController draws the PANEL ones -, and the group's CUSTOM REACT view places each
// renderer into the element it rendered for that row. A property grouped in COLUMNS is drawn once per row AND column:
// its key is the CELL's, the row's with the column's (GGroupObjectValue.getFullKey), and the view places each renderer
// into the element it rendered for that row and column.
//
// Not to be confused with the GRID's `record` container, which is an ordinary panel container whose content follows the
// group's CURRENT object (the map and calendar popups). Nothing here is cloned from a design container.
//
// It is a panel controller because such a renderer IS a panel renderer - same widget, same readers, same edit path - so
// the reader forwarding comes from the shared base unchanged; what differs is only how a key is read and where the
// widget goes, which is what the base leaves to each kind of panel.
public final class GPlatformRowsPanelController extends GPlatformPanelController {

    private final GGroupObject group;
    // the rows its renderers follow: the rows' part where React draws them - a platform-drawn list property is only
    // where React draws its group's rows (FormView.isPlatformDrawn)
    private final GReactFormData.Rows rows;

    // the element React gave for each (row, property), and where that property's renderer for that row is put. The
    // renderer itself is NOT kept here - the property's own controller is the record of it - and the two arrive in
    // either order: React can render a row before its renderer exists, and a renderer can exist before React renders
    // anything. The mirror of the form panel's columnPanels: keyed by the axis this controller draws on.
    private final PlacedViews<RowProperty> placed = new PlacedViews<>(new PlacedViews.Views<RowProperty>() {
        @Override
        public PlacedViews.Problem problem(RowProperty key) {
            // the group's rows decide, and not whether a renderer happens to still exist: React renders before the
            // renderers are reconciled, so a row already gone can still have the one that is about to be destroyed
            if (!getRowKeys().contains(getRowKey(key.key)))
                return new PlacedViews.Problem("the row given to '" + key.property.sID + "' is not in the group any more",
                        "the row given to '" + key.property.sID + "' is not one of the group's rows any"
                                + " more, so nothing will ever be placed there");
            // ... and so do the rows of its column groups, of a property grouped in COLUMNS
            if (!formController.getColumnKeys(key.property).contains(key.property.filterColumnKeys(key.key)))
                return new PlacedViews.Problem("the column given to '" + key.property.sID + "' is not a column of it any more",
                        "the column given to '" + key.property.sID + "' is not one of its columns any"
                                + " more, so nothing will ever be placed there");
            return null;
        }

        @Override
        public boolean place(RowProperty key, Element host) {
            ComponentViewWidget view = getView(key.key, key.property);
            if (view == null)
                return false;

            view.appendTo(host);
            GwtClientUtils.clearCustomViewError(host);
            return true;
        }

        @Override
        public void park(RowProperty key) {
            ComponentViewWidget view = getView(key.key, key.property);
            if (view != null) // back to waiting, NOT destroyed: React unmounts a row merely by scrolling it out of view
                view.appendTo(getParkElement());
        }

        // the showing widget, which every kind of renderer view has - an inline one (a caption beside the value) has no
        // single widget
        @Override
        public void resized(RowProperty key) {
            FlexTabbedPanel.scheduleOnResize(getView(key.key, key.property).getShowingWidget());
        }
    });

    // what its renderers are attached to: each property's to a panel of its own in the form's (invisible) attach
    // container, as the form panel lays each property's out in a panel of its own (columnPanels) - there are pages of
    // rows of them, and a page read removes a page of rows' renderers
    private final AttachPanels<GPropertyDraw> attachPanels;

    // JSX can name the same property differently: the diagnostic keeps that spelling, while ownership depends only
    // on the renderer's key - the row, with the column of a property grouped in COLUMNS - and the property
    private static final class RowProperty {
        final GGroupObjectValue key;
        final GPropertyDraw property;
        final String name;

        RowProperty(GGroupObjectValue key, GPropertyDraw property, String name) {
            this.key = key;
            this.property = property;
            this.name = name;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof RowProperty && key.equals(((RowProperty) other).key)
                    && property.equals(((RowProperty) other).property);
        }

        @Override
        public int hashCode() {
            return 31 * key.hashCode() + property.hashCode();
        }

        @Override
        public String toString() {
            return name;
        }
    }

    public GPlatformRowsPanelController(GFormController formController, GGroupObject group, GReactFormData.Rows rows) {
        super(formController);

        this.group = group;
        this.rows = rows;
        this.attachPanels = new AttachPanels<>(formController.getFormLayout().attachContainer);
    }

    // a property can be dropped outright - its own SHOWIF going false does that - with no key diff preceding it, so its
    // renderers have to be taken out here, or they would stay in their rows, editable, after the server hid them.
    // Its HOSTS deliberately stay, unlike the form panel's columnPanels: React is still rendering those rows and will
    // not call place again for them, so dropping the hosts would leave the property unplaceable if it comes back
    @Override
    public void removeProperty(GPropertyDraw property) {
        GPropertyPanelController propertyController = propertyControllers.get(property);
        if (propertyController != null)
            propertyController.removeAllRenderers();

        super.removeProperty(property);
    }


    // the view that draws its rows goes while the form stays - the grid shows another of its views (GReactCustom) -:
    // its renderers go for good, their widgets with them, which the form's own closing leaves to the page (destroy)
    public void remove() {
        propertyControllers.foreachValue(propertyController -> {
            propertyController.destroyRenderers();
            propertyController.removeAllRenderers();
        });
    }

    // ---- placement ----

    @Override
    public GGroupObjectValue getRendererKey(GPropertyDraw property, GGroupObjectValue fullCurrentKey) {
        // the key of the CELL (GPropertyDraw.getCellKey): the group's own ROW key - which for a group of a TREE is the
        // whole path down to it -, with its column's of a property grouped in COLUMNS. The renderers are registered
        // under exactly those keys (getRendererKeys), so narrowing to the group's own objects here made every lookup
        // miss - and a missed renderer records no optimistic value and no loading state, so a lost edit reads as a slow
        // server rather than as a bug. A full key that holds no row of the group, or no column of the property, is no
        // renderer's
        return property.getCellKey(fullCurrentKey, null);
    }

    @Override
    public GGroupObjectValue getRowKey(GGroupObjectValue rendererKey) {
        return group.getRowKey(rendererKey); // the row's part of the key: that is what makes the renderer read and write that row
    }

    @Override
    public void addRenderer(GGroupObjectValue rendererKey, GPropertyDraw property, ComponentViewWidget view, int index) {
        // attached (attachPanels), so it has events and sizing, while its element waits in the form's park until React
        // shows the row - the same park the platform-drawn children use
        view.attachTo(attachPanels.get(property), getParkElement());

        placed.retryPending(new RowProperty(rendererKey, property, property.sID));
    }

    @Override
    public void removeRenderer(GGroupObjectValue rendererKey, GPropertyDraw property, ComponentViewWidget view) {
        placed.viewRemoved(new RowProperty(rendererKey, property, property.sID), true);
        view.remove(attachPanels.get(property));
    }

    @Override
    public boolean recreateRendererOnMove(int oldIndex, int newIndex) {
        return false; // React decides where a row appears; the order the keys arrived in is not a layout
    }

    @Override
    public boolean shouldCreateRenderers(GPropertyDraw property) {
        return true; // a per-row renderer IS the row's editor, so it exists whenever its row does
    }

    @Override
    public Widget getFormWidget(GPropertyDraw property) {
        return null; // the form lays out nothing for this property - every renderer of it lives in a row
    }

    @Override
    public ArrayList<GGroupObjectValue> getRendererKeys(ArrayList<GGroupObjectValue> columnKeys) {
        // drawn per ROW - the rows' own list, as it is, where the property is not grouped in columns - and, of a
        // property grouped in COLUMNS, per column in each
        ArrayList<GGroupObjectValue> rowKeys = getRowKeys();
        if (columnKeys.equals(GGroupObjectValue.SINGLE_EMPTY_KEY_LIST))
            return rowKeys;
        ArrayList<GGroupObjectValue> rendererKeys = new ArrayList<>();
        for (GGroupObjectValue rowKey : rowKeys)
            for (GGroupObjectValue columnKey : columnKeys)
                rendererKeys.add(GGroupObjectValue.getFullKey(rowKey, columnKey));
        return rendererKeys;
    }

    @Override
    public boolean isSingleRenderer(GPropertyDraw property) {
        return false; // one renderer per row of the group, so they come and go with the rows
    }

    @Override
    public GGroupObjectValue getFocusKey(ArrayList<GGroupObjectValue> keys) {
        // focus belongs to the CURRENT row, never to whichever row happened to be placed first - and the projection
        // already knows which that is, including right after the view changed it optimistically. In its first column,
        // as in the form's panel
        GGroupObjectValue rowKey = formController.getGroupController(group).getSelectedKey();
        if (rowKey != null)
            for (GGroupObjectValue key : keys)
                if (rowKey.equals(getRowKey(key)))
                    return key;
        return null;
    }

    // ---- hosts, registered by the react view as it renders rows ----

    public boolean place(String name, GGroupObjectValue rendererKey, GPropertyDraw property, Element host) {
        return placed.mount(new RowProperty(rendererKey, property, name), host);
    }

    public void unplace(GGroupObjectValue rendererKey, GPropertyDraw property, Element host) {
        placed.unmount(new RowProperty(rendererKey, property, property.sID), host);
    }

    // ---- data ----

    // the rows this group is showing, straight from the part React draws them as, which already tracks them - including
    // an optimistic add or delete, which a copy taken from the server's changes would not see until the server
    // confirmed it. The current object is read the same way, and for the same reason. The part's own list, not a copy:
    // it puts a new list in place whenever the rows change and never changes one (GReactFormData.Rows), so the
    // controllers may keep the one they are given to compare the next set against.
    private ArrayList<GGroupObjectValue> getRowKeys() {
        return rows.getRows();
    }

    // the renderers follow the group's rows, not what React has shown: a renderer that existed only while its row was
    // on screen would be rebuilt whenever React re-rendered, losing focus and any edit halfway through a keystroke
    public void updateRowRenderers() {
        propertyControllers.foreachValue(propertyController -> {
            // only when the RENDERER KEYS changed - the rows, or the columns of a property grouped in COLUMNS: an update
            // that carried values reaches the renderers through the ordinary per-property path, and reconciling every
            // renderer of every row for it would be most of the work of a form update, done for nothing
            if (propertyController.updateKeys(formController.getColumnKeys(propertyController.property)))
                propertyController.update();
        });
    }

    // ---- internals ----

    private Element getParkElement() {
        return formController.getFormLayout().park;
    }

    // the widget of the renderer this property draws for this row, from the property's own controller - the single
    // record of it, so a renderer that controller dropped can never be found here
    private ComponentViewWidget getView(GGroupObjectValue rendererKey, GPropertyDraw property) {
        GPropertyPanelController propertyController = propertyControllers.get(property);
        PanelRenderer renderer = propertyController != null ? propertyController.getRenderer(rendererKey) : null;
        return renderer != null ? renderer.getComponentViewWidget() : null;
    }
}

package lsfusion.gwt.client.form.design.view;

import lsfusion.gwt.client.form.object.panel.controller.GPlatformRowsPanelController;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.dom.client.Element;
import lsfusion.gwt.client.base.GwtClientUtils;
import lsfusion.gwt.client.base.jsni.NativeHashMap;
import lsfusion.gwt.client.base.jsni.NativeStringMap;
import lsfusion.gwt.client.base.view.PlacedViews;
import lsfusion.gwt.client.base.view.ReactRoot;
import lsfusion.gwt.client.form.controller.GFormController;
import lsfusion.gwt.client.form.object.GGroupObjectValue;
import lsfusion.gwt.client.form.property.GPropertyDraw;

// WHAT A FORM'S REACT VIEW PLACES with <Platform name/> - the view of a react container (ReactContainerView), or of a
// component that is not a container whose custom is a React component (ReactBaseComponentView): given a row, the
// renderer of a platform-drawn grid property of a group whose rows the view draws, for both kinds - the row's, or, of a
// property grouped in COLUMNS, the one of the row and the column given; given none, what the kind places whole
// (placeView). Its hosts hold views of the form, which the layout styles by their marks
abstract class ReactViewPlacement implements ReactRoot.Placement {
    final GFormController formController;
    final GReactFormData.ViewState state;
    // the placement each <Platform> made, by its host and its name - a component may give one element to several
    // <Platform>s, their refs merged (PlacedViews.hostNames) -, which its cleanup undoes (unmount). Sacrificed for a
    // protocol whose cleanup says no column: two <Platform>s of ONE name given one element - two cells of a property
    // grouped in COLUMNS - are not told apart, the second's placement taking the first's place
    private final NativeHashMap<Element, NativeStringMap<PlatformPlacement>> placements = new NativeHashMap<>();
    // the handle of each column a <Platform> has named here, the first key equal to it: one object per column, whatever
    // names it and however the form rebuilds its list of the column's keys - which no text of its objects' values is,
    // a time's cut to its seconds. Sacrificed: kept while the view lives, so a view whose columns keep coming anew
    // holds every one it has placed
    private final NativeHashMap<GGroupObjectValue, GGroupObjectValue> columnHandles = new NativeHashMap<>();

    ReactViewPlacement(GFormController formController, GReactFormData.ViewState state) {
        this.formController = formController;
        this.state = state;
    }

    @Override
    public void mount(String name, Element host, JavaScriptObject row, JavaScriptObject column) {
        PlatformPlacement placement = getPlacement(name, row, column);
        NativeStringMap<PlatformPlacement> hostPlacements = placements.get(host);
        if (hostPlacements == null)
            placements.put(host, hostPlacements = new NativeStringMap<>());
        hostPlacements.put(name, placement);
        placement.mount(host);
    }

    @Override
    public void unmount(String name, Element host, JavaScriptObject row) {
        NativeStringMap<PlatformPlacement> hostPlacements = placements.get(host);
        PlatformPlacement placement = hostPlacements != null ? hostPlacements.remove(name) : null;
        if (placement == null)
            return;
        if (hostPlacements.isEmpty())
            placements.remove(host);
        placement.unmount(host);
    }

    @Override
    public ReactRoot.Host getHost() {
        return new ReactRoot.MarkedHost(); // a host here holds a view of the form, which the layout styles by its marks
    }

    // a React component the platform draws in what a host here holds - a property's CUSTOM, a group's, the view of a
    // react container or of another component - is a part of this view's tree
    @Override
    public boolean embeds() {
        return true;
    }

    // ... what a name given no row places: a view of the kind's, or a mistake
    abstract PlatformPlacement placeView(String name);

    // HOW a <Platform name> places what it names, decided here on mount, into one kind: what the
    // name names here - a component by its design identifier, a property by the name the view has for it, o.qty -, one
    // view of it (placeView), or, for a platform-drawn grid property of a group this view draws, its renderer for the
    // row given, which has to be a row of that group (a tree's row of a group below passes, narrowed to the path down
    // to it, as a group's change(row) takes it) - and, of a property grouped in COLUMNS, the column given, named as a
    // member's call names one; and a placement that can never work, its mistake shown in the host - a platform-drawn
    // grid property with no row, a row that is no row or not the group's, a row or a column for what has one view, a
    // property in columns with no column, a column for one that is not.
    // The host's ref undoes the placement it made (F1): a column can have gone by the time React takes its host down.
    // React runs every ref detach of a commit before any attach, so a mount can never race an unmount of the same
    // child: a second live host for one name and one cell is always a duplicate
    private PlatformPlacement getPlacement(String name, JavaScriptObject row, JavaScriptObject column) {
        GPropertyDraw property = state.getRowPlatformProperty(name);
        // a column may be its key, and a key of 0 or '' is no null: asked as a JS value, not as a Java reference
        boolean noColumn = GwtClientUtils.isUndefinedOrNull(column);
        if (row == null) {
            if (property == null)
                return noColumn ? placeView(name) : new FailedPlatformPlacement(new PlacedViews.Problem(
                        "'" + name + "' takes no column",
                        "'" + name + "' is placed whole - all the columns of a panel property grouped in columns too -:"
                                + " its <Platform> is given no column"));
            // without the row the host would wait for a single view that is never built - silently, for good
            return new FailedPlatformPlacement(new PlacedViews.Problem(
                    "'" + name + "' is drawn per row, so its <Platform> needs a row",
                    "'" + name + "' is a property the platform draws per row: its <Platform> is given the row it"
                            + " belongs to - <Platform name=\"" + name + "\" row={row}/> -, since each row has a"
                            + " renderer of its own"));
        }
        GGroupObjectValue key = GGroupObjectValue.resolveObject(row);
        if (key == null)
            return new FailedPlatformPlacement(new PlacedViews.Problem(
                    "the `row` given to '" + name + "' is not a row",
                    "the `row` passed to '" + name + "' does not identify a row: pass the row object from the projected"
                            + " data, not its key"));
        if (property == null)
            return new FailedPlatformPlacement(new PlacedViews.Problem(
                    "'" + name + "' is not a grid property this view places per row",
                    "'" + name + "' is given a row, but it names no grid property the platform draws of a group the"
                            + " React view of '" + state.scope.sID + "' draws - named as its column entry is keyed in the"
                            + " view's data -, so nothing is drawn per row for it here"));
        GGroupObjectValue rowKey = property.groupObject.getRowKey(key);
        if (rowKey == null)
            return new FailedPlatformPlacement(new PlacedViews.Problem(
                    "the `row` given to '" + name + "' is not a row of '" + property.groupObject.getSID() + "'",
                    "the `row` passed to '" + name + "' is a row of another group: '" + name + "' is drawn per row of '"
                            + property.groupObject.getSID() + "'"));
        GGroupObjectValue columnKey = GGroupObjectValue.EMPTY;
        if (property.hasColumnGroupObjects()) {
            if (noColumn)
                return new FailedPlatformPlacement(new PlacedViews.Problem(
                        "'" + name + "' is grouped in columns, so its <Platform> needs a column",
                        "'" + name + "' is grouped in columns: its <Platform> is given the column beside the row -"
                                + " <Platform name=\"" + name + "\" row={row} column={column}/> -, since each row has a"
                                + " renderer per column"));
            columnKey = readColumn(property, column);
            if (columnKey == null)
                return new FailedPlatformPlacement(new PlacedViews.Problem(
                        "the `column` given to '" + name + "' is not a column of it",
                        "the `column` passed to '" + name + "' names no column of it: pass a column of its entry's"
                                + " `columns`, its objects handle, its key, or its objects' values"));
        } else if (!noColumn)
            return new FailedPlatformPlacement(new PlacedViews.Problem(
                    "'" + name + "' takes no column",
                    "'" + name + "' is not grouped in columns: its <Platform> is given the row alone"));
        return new PlatformRowPlacement(formController, name, property, GGroupObjectValue.getFullKey(rowKey, columnKey));
    }
    // the column a <Platform name column> names, read once, as mount reads it (getPlacement): its handle, which mount
    // is given and the registry keeps the host by - one object per column (columnHandles) -; null where it names no
    // column of the name's property
    @Override
    public JavaScriptObject columnOf(String name, JavaScriptObject column) {
        GPropertyDraw property = state.getRowPlatformProperty(name);
        GGroupObjectValue columnKey = property != null && property.hasColumnGroupObjects()
                ? readColumn(property, column) : null;
        if (columnKey == null)
            return null;
        GGroupObjectValue handle = columnHandles.get(columnKey);
        if (handle == null)
            columnHandles.put(columnKey, handle = columnKey);
        return asHandle(handle);
    }
    private static native JavaScriptObject asHandle(GGroupObjectValue handle) /*-{
        return handle;
    }-*/;
    // ... the column of a property grouped in COLUMNS a <Platform> names: one the form has of it now, null where it
    // names none
    private GGroupObjectValue readColumn(GPropertyDraw property, JavaScriptObject column) {
        return GReactFormData.resolveColumn(property, formController.getColumnKeys(property), column,
                formController.getForm());
    }

    // one <Platform>'s placement, of the kind getPlacement decides
    abstract static class PlatformPlacement {
        abstract void mount(Element host);
        abstract void unmount(Element host);
    }
    // ... a renderer per row: the row - with the column, of a property grouped in COLUMNS: the renderer's key - says
    // which goes in the host, and the rows panel controller of the rows holds them. A row React unmounts - scrolled
    // out, say - sends its renderer back to waiting, it is NOT dropped
    private static final class PlatformRowPlacement extends PlatformPlacement {
        final GFormController formController;
        final String name;
        final GPropertyDraw property;
        final GGroupObjectValue rendererKey;

        PlatformRowPlacement(GFormController formController, String name, GPropertyDraw property, GGroupObjectValue rendererKey) {
            this.formController = formController;
            this.name = name;
            this.property = property;
            this.rendererKey = rendererKey;
        }

        @Override
        void mount(Element host) {
            // the property, not the name JSX used: the ledger of who holds which row is the property's own
            formController.getRowsPanelController(property).place(name, rendererKey, property, host);
        }

        @Override
        void unmount(Element host) {
            // none where the rows' view went before React took its hosts down - a grid's view switched (GReactCustom)
            GPlatformRowsPanelController rowsPanelController = formController.getRowsPanelController(property);
            if (rowsPanelController != null)
                rowsPanelController.unplace(rendererKey, property, host);
        }
    }
    // ... and one that can never work: its mistake is shown in the host, which holds it until the host goes
    static final class FailedPlatformPlacement extends PlatformPlacement {
        final PlacedViews.Problem problem;

        FailedPlatformPlacement(PlacedViews.Problem problem) {
            this.problem = problem;
        }

        @Override
        void mount(Element host) {
            problem.show(host);
        }

        @Override
        void unmount(Element host) {
            GwtClientUtils.clearCustomViewError(host);
        }
    }
}

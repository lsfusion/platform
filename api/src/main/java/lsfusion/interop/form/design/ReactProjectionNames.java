package lsfusion.interop.form.design;

// the names a react view's projection WRITES, part by part - on a group's node, data.<group> and its member
// controller.<group>, on a row of the group's rows, on a react container's controller -: the server refuses a form
// that would give a property one of them where the part is drawn (FormView.getReservedNodeNames, getReservedRowNames),
// and the web client writes them (GReactFormData, whose test checks that a part writes no other). Each list is one
// constant, its names joined by commas: a compile-time constant, which the GWT client reads too, with no source of
// this module - and which GWT's unit cache does not see change: after a change here, the war's compile sees it once
// web-client/target/gwt-unitCache is dropped (a build from scratch has none); the client's tests keep no such cache
public class ReactProjectionNames {
    // what a react container's controller carries beside its members: the form's controller and the batch
    public static final String CONTROLLER = "form,batch";
    // what every group's node carries, whatever is drawn in its scope: its index, its verb
    public static final String NODE_OWN = "properties,change";
    // ... and the node of a group not in LIST view - in PANEL view, or TOOLBAR, or POPUP -, wherever it is: the group's
    // current object, which it shows alone (GroupNode)
    public static final String PANEL_NODE_OWN = "current";
    // the rows' part of a group (RowsPart), a tree's group's too, where the rows are drawn: on the node, and on a row
    public static final String GRID_PART = "list,byKey,keys,options";
    public static final String GRID_ROW = "key,current,objects,objectValues,background,foreground,selected";
    // ... and of a group of a tree (TreeRowsPart): its node verbs - not the tree's own part (TreeTablePart), which
    // carries no property -: on the node, and on a row
    public static final String TREE_PART = "expand,collapse,toggle,expandAll,collapseAll";
    public static final String TREE_ROW = "parent,hasChildren,expanded,loading";
    // ... and of a list's group not in a tree (GridRowsPart): the view's own filters of its rows, on the node
    public static final String VIEW_FILTERS_PART = "viewFilters";
    // ... and what selects its rows and columns, and copies and pastes those selected, on the node
    public static final String SELECTION_PART = "selectAll,copy,paste";
    // the sortings' part, of a list's group, with its rows - a tree's are on the tree's node, which carries no property
    public static final String ORDERS_PART = "orders";
    // the user filters' part, where what FILTERS(g) holds is drawn
    public static final String FILTERS_PART = "filters,filterProperties";
    // the part of the FILTERs of a group's properties, where FILTER(<property>) is drawn - on the node of the group of
    // the filter's property, a tree's group's too: one name for all of them, each under it by its property's name
    public static final String FILTER_PART = "filter";
    // their controls' part, where FILTERCONTROLS(g) is drawn
    public static final String FILTER_CONTROLS_PART = "addFilter,applyFilters,resetFilters,filtersPending,filtersManual";
    // the toolbar's part, where TOOLBARSYSTEM(g) is drawn - every button's, whatever the design's flags say, its
    // show... flags being the platform's alone: the statistics, the export, the manual update, the filter button, the
    // view switch
    public static final String TOOLBAR_PART = "getStatistics,export,manual,updatePending,update,filterControlsVisible,listView,listViews";
}

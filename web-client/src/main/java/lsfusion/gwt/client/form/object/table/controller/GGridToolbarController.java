package lsfusion.gwt.client.form.object.table.controller;

import lsfusion.gwt.client.form.object.table.grid.controller.GGridController;
import lsfusion.gwt.client.form.object.table.grid.view.GListViewType;

// ... of a LIST's group - TOOLBARSYSTEM(g): besides what its rows give it, the view the table shows and the state of
// the group's update
public interface GGridToolbarController extends GToolbarController<GGridController> {
    // the view the table shows, which it shows
    void showView(GListViewType view);

    // whether the server holds changes of the group back, as the form tells it with the delta that changes it
    // (GFormController.update)
    void updateState(boolean pending);

    // ... and the group's update mode, manual or not, as the form changes it (GFormController.changeUpdateMode) - what the
    // server holds back stays as it said (updateState)
    void showUpdateMode(boolean manual);
}

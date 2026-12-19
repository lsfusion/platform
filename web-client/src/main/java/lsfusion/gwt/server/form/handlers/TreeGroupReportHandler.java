package lsfusion.gwt.server.form.handlers;

import lsfusion.base.file.FileData;
import lsfusion.gwt.client.controller.remote.action.form.TreeGroupReport;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.interop.form.object.table.grid.user.design.FormUserPreferences;
import lsfusion.interop.form.remote.RemoteFormInterface;

import java.rmi.RemoteException;

public class TreeGroupReportHandler extends TableReportHandler<TreeGroupReport> {
    public TreeGroupReportHandler(MainDispatchServlet servlet) {
        super(servlet);
    }

    @Override
    protected FileData getReport(RemoteFormInterface remoteForm, TreeGroupReport action, FormUserPreferences preferences) throws RemoteException {
        return (FileData) remoteForm.getTreeGroupReportData(action.requestIndex, action.lastReceivedRequestIndex, action.groupObjectID, preferences);
    }
}

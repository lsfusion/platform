package lsfusion.gwt.server.form.handlers;

import lsfusion.base.file.FileData;
import lsfusion.gwt.client.controller.remote.action.form.GroupReport;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.gwt.server.convert.ClientActionToGwtConverter;
import lsfusion.interop.form.object.table.grid.user.design.FormUserPreferences;
import lsfusion.interop.form.print.FormPrintType;
import lsfusion.interop.form.print.ReportGenerationData;
import lsfusion.interop.form.remote.RemoteFormInterface;

import java.rmi.RemoteException;

public class GroupReportHandler extends TableReportHandler<GroupReport> {
    public GroupReportHandler(MainDispatchServlet servlet) {
        super(servlet);
    }

    @Override
    protected FileData getReport(RemoteFormInterface remoteForm, GroupReport action, FormUserPreferences preferences) throws RemoteException {
        Object reportData = remoteForm.getGroupReportData(action.requestIndex, action.lastReceivedRequestIndex, action.groupObjectID, preferences);
        if (reportData instanceof FileData)
            return (FileData) reportData;
        return ClientActionToGwtConverter.exportToFileByteArray(servlet, (ReportGenerationData) reportData, FormPrintType.XLSX, null, null, action.jasperReportsIgnorePageMargins);
    }
}

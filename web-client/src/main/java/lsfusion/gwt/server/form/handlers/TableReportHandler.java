package lsfusion.gwt.server.form.handlers;

import lsfusion.base.file.FileData;
import lsfusion.base.file.MCPFile;
import lsfusion.gwt.client.controller.remote.action.form.GroupReportResult;
import lsfusion.gwt.client.controller.remote.action.form.TableReport;
import lsfusion.gwt.server.FileUtils;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.gwt.server.convert.GwtToClientConverter;
import lsfusion.gwt.server.form.FormActionHandler;
import lsfusion.http.provider.form.FormSessionObject;
import lsfusion.interop.form.object.table.grid.user.design.FormUserPreferences;
import lsfusion.interop.form.remote.RemoteFormInterface;
import net.customware.gwt.dispatch.server.ExecutionContext;

import java.rmi.RemoteException;

import static lsfusion.gwt.server.FileUtils.DEFAULT_REPORT_NAME;

public abstract class TableReportHandler<A extends TableReport> extends FormActionHandler<A, GroupReportResult> {
    protected TableReportHandler(MainDispatchServlet servlet) {
        super(servlet);
    }

    @Override
    public GroupReportResult executeEx(A action, ExecutionContext context) throws RemoteException {
        FormSessionObject form = getFormSessionObject(action.formSessionID);
        FileData file = getReport(form.remoteForm, action, GwtToClientConverter.getInstance().convertFormUserPreferences(action.preferences));
        // a big file by a link the form keeps (saveFormFile), as page eval's: the agent may read it again while the form is open
        return new GroupReportResult(action.returnFile
                ? MCPFile.render(file, DEFAULT_REPORT_NAME, () -> FileUtils.saveFormFile(file, DEFAULT_REPORT_NAME, form.savedTempFiles)).toString()
                : FileUtils.exportFile(file, null));
    }

    protected abstract FileData getReport(RemoteFormInterface remoteForm, A action, FormUserPreferences preferences) throws RemoteException;
}

package lsfusion.gwt.server.form.handlers;

import lsfusion.base.file.FileData;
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

public abstract class TableReportHandler<A extends TableReport> extends FormActionHandler<A, GroupReportResult> {
    protected TableReportHandler(MainDispatchServlet servlet) {
        super(servlet);
    }

    @Override
    public GroupReportResult executeEx(A action, ExecutionContext context) throws RemoteException {
        FormSessionObject form = getFormSessionObject(action.formSessionID);
        FileData file = getReport(form.remoteForm, action, GwtToClientConverter.getInstance().convertFormUserPreferences(action.preferences));
        return new GroupReportResult(FileUtils.exportFile(file, null));
    }

    protected abstract FileData getReport(RemoteFormInterface remoteForm, A action, FormUserPreferences preferences) throws RemoteException;
}

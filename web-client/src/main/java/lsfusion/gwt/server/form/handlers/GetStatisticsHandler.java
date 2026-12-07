package lsfusion.gwt.server.form.handlers;

import lsfusion.gwt.client.controller.remote.action.form.GetStatistics;
import lsfusion.gwt.client.form.object.table.grid.user.toolbar.GColumnStatistics;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.gwt.server.convert.ClientFormChangesToGwtConverter;
import lsfusion.gwt.server.convert.GwtToClientConverter;
import lsfusion.gwt.server.form.FormActionHandler;
import lsfusion.http.provider.form.FormSessionObject;
import lsfusion.interop.form.object.table.grid.user.toolbar.ColumnStatistics;
import net.customware.gwt.dispatch.server.ExecutionContext;

import java.rmi.RemoteException;

public class GetStatisticsHandler extends FormActionHandler<GetStatistics, GColumnStatistics> {
    private static final GwtToClientConverter gwtConverter = GwtToClientConverter.getInstance();
    private static final ClientFormChangesToGwtConverter clientValuesConverter = ClientFormChangesToGwtConverter.getInstance();

    public GetStatisticsHandler(MainDispatchServlet servlet) {
        super(servlet);
    }

    @Override
    public GColumnStatistics executeEx(GetStatistics action, ExecutionContext context) throws RemoteException {
        FormSessionObject form = getFormSessionObject(action.formSessionID);
        ColumnStatistics statistics = form.remoteForm.getStatistics(action.requestIndex, action.lastReceivedRequestIndex, action.groupObjectID, gwtConverter.convertOrCast(action.type), action.propertyID, (byte[]) gwtConverter.convertOrCast(action.columnKey));
        if (statistics == null) // a late request, not run (RemoteRequestObject.processRMIRequest)
            return null;

        GColumnStatistics result = new GColumnStatistics();
        result.rows = statistics.rows;
        result.filled = statistics.filled;
        result.checked = statistics.checked;
        result.distinct = statistics.distinct;
        result.mostFrequent = clientValuesConverter.convertOrCast(statistics.mostFrequent);
        result.mostFrequentCount = statistics.mostFrequentCount;
        result.min = clientValuesConverter.convertOrCast(statistics.min);
        result.max = clientValuesConverter.convertOrCast(statistics.max);
        result.range = statistics.range;
        result.sum = statistics.sum;
        result.average = statistics.average;
        result.median = statistics.median;
        result.negative = statistics.negative;
        result.minLength = statistics.minLength;
        result.maxLength = statistics.maxLength;
        return result;
    }
}

package lsfusion.gwt.server.navigator.handlers;

import lsfusion.client.form.property.cell.ClientAsync;
import lsfusion.gwt.client.base.result.ListResult;
import lsfusion.gwt.client.controller.remote.action.navigator.GetNavigatorAsyncValues;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.gwt.server.form.handlers.GetAsyncValuesHandler;
import lsfusion.gwt.server.navigator.NavigatorActionHandler;
import lsfusion.http.provider.form.FormSessionObject;
import net.customware.gwt.dispatch.server.ExecutionContext;

import java.rmi.RemoteException;

public class GetNavigatorAsyncValuesHandler extends NavigatorActionHandler<GetNavigatorAsyncValues, ListResult> {

    public GetNavigatorAsyncValuesHandler(MainDispatchServlet servlet) {
        super(servlet);
    }

    @Override
    protected String getActionDetails(GetNavigatorAsyncValues action) {
        return null; // too many logs
    }

    @Override
    public ListResult executeEx(GetNavigatorAsyncValues action, ExecutionContext context) throws RemoteException {
        return GetAsyncValuesHandler.convertAsyncValues(
                ClientAsync.deserialize(getRemoteNavigator(action).getAsyncValues(action.value, action.index), null),
                new FormSessionObject(null, null, action.sessionID), servlet);
    }
}

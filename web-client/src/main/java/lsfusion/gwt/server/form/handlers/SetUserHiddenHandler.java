package lsfusion.gwt.server.form.handlers;

import lsfusion.gwt.client.controller.remote.action.form.SetUserHidden;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.gwt.server.form.BatchRequestHandler;
import lsfusion.interop.form.remote.BatchRequest;

public class SetUserHiddenHandler extends BatchRequestHandler<SetUserHidden> {
    public SetUserHiddenHandler(MainDispatchServlet servlet) {
        super(servlet);
    }

    @Override
    public BatchRequest getBatchRequest(SetUserHidden action) {
        return new BatchRequest.SetUserHidden(action.componentID, action.hidden);
    }
}

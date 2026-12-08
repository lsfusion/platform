package lsfusion.gwt.server.form.handlers;

import lsfusion.gwt.client.controller.remote.action.form.SetTabActive;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.gwt.server.form.BatchRequestHandler;
import lsfusion.interop.form.remote.BatchRequest;

public class SetTabActiveHandler extends BatchRequestHandler<SetTabActive> {
    public SetTabActiveHandler(MainDispatchServlet servlet) {
        super(servlet);
    }

    @Override
    public BatchRequest getBatchRequest(SetTabActive action) {
        return new BatchRequest.SetTabActive(action.tabID, action.event);
    }
}

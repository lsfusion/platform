package lsfusion.gwt.server.form.handlers;

import com.google.common.base.Throwables;
import lsfusion.gwt.client.controller.remote.action.form.PasteValue;
import lsfusion.gwt.client.controller.remote.action.form.ServerResponseResult;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.gwt.server.convert.GwtToClientConverter;
import lsfusion.gwt.server.form.FormServerResponseActionHandler;
import net.customware.gwt.dispatch.server.ExecutionContext;

import java.io.IOException;
import java.rmi.RemoteException;

import static java.util.Collections.singletonList;
import static java.util.Collections.singletonMap;
import static lsfusion.base.BaseUtils.serializeObject;

public class PasteValueHandler extends FormServerResponseActionHandler<PasteValue> {
    public PasteValueHandler(MainDispatchServlet servlet) {
        super(servlet);
    }

    @Override
    public ServerResponseResult executeEx(PasteValue action, ExecutionContext context) throws RemoteException {
        GwtToClientConverter converter = GwtToClientConverter.getInstance();
        byte[] value;
        try {
            value = serializeObject(converter.convertOrCast(action.value));
        } catch (IOException e) {
            throw Throwables.propagate(e);
        }
        return getServerResponseResult(action, remoteForm -> remoteForm.pasteMulticellValue(action.requestIndex, action.lastReceivedRequestIndex,
                singletonMap(action.propertyID, singletonList(converter.convertGroupObjectValue(action.fullKey))),
                singletonMap(action.propertyID, value), singletonMap(action.propertyID, action.rawValue)));
    }
}

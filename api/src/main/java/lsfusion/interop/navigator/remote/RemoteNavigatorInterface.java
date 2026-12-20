package lsfusion.interop.navigator.remote;

import lsfusion.base.Pair;
import lsfusion.interop.action.ServerResponse;
import lsfusion.interop.connection.RemoteConnectionInterface;
import lsfusion.interop.form.remote.RemoteFormInterface;
import lsfusion.interop.navigator.ClientInfo;
import lsfusion.interop.navigator.NavigatorScheduler;

import java.rmi.RemoteException;

public interface RemoteNavigatorInterface extends RemoteConnectionInterface {

    // separate methods, because has complex response serialization (and it will be an overhead using virtual navigator actions anyway)

    byte[] getNavigatorTree() throws RemoteException;

    // main interface

    ServerResponse voidNavigatorAction(long requestIndex, long lastReceivedRequestIndex, long waitRequestIndex) throws RemoteException;

    // type : 1 - an element of the navigator by its canonical name, 2 - a notification by its id (and the result); an
    // action by its name runs through exec
    ServerResponse executeNavigatorAction(long requestIndex, long lastReceivedRequestIndex, String actionSID, int type, byte[] pushAsyncResult) throws RemoteException;

    ServerResponse executeNavigatorSchedulerAction(long requestIndex, long lastReceivedRequestIndex, NavigatorScheduler navigatorScheduler) throws RemoteException;

    // async events : waiting INPUT

    byte[] getAsyncValues(String value, int index) throws RemoteException;

    void logClientException(String hostname, Throwable t) throws RemoteException;

    // separate methods, because used really often (and it will be an overhead using virtual navigator actions anyway)

    ClientCallBackInterface getClientCallBack() throws RemoteException;

    // external
    
    Pair<RemoteFormInterface, String> createFormExternal(String json) throws RemoteException;

    void updateClientInfo(ClientInfo clientInfo) throws RemoteException;

    void updateServiceClientInfo(String subscription, String clientId) throws RemoteException;
}
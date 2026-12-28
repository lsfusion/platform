package lsfusion.gwt.server;

import com.google.gwt.user.client.rpc.IncompatibleRemoteServiceException;
import com.google.gwt.user.server.rpc.SerializationPolicy;
import com.google.gwt.user.server.rpc.SerializationPolicyLoader;
import lsfusion.base.ExceptionUtils;
import lsfusion.gwt.client.base.exception.AuthenticationDispatchException;
import lsfusion.gwt.client.base.exception.RemoteInternalDispatchException;
import lsfusion.gwt.client.base.exception.RemoteMessageDispatchException;
import lsfusion.gwt.client.base.exception.RemoteRetryException;
import lsfusion.gwt.client.controller.remote.action.BaseAction;
import lsfusion.gwt.server.form.handlers.*;
import lsfusion.gwt.server.logics.handlers.GenerateIDHandler;
import lsfusion.gwt.server.navigator.handlers.*;
import lsfusion.http.authentication.LSFAuthenticationToken;
import lsfusion.http.provider.SessionInvalidatedException;
import lsfusion.http.provider.form.FormProvider;
import lsfusion.http.provider.logics.LogicsProvider;
import lsfusion.http.provider.navigator.NavigatorProvider;
import lsfusion.interop.base.exception.AuthenticationException;
import lsfusion.interop.base.exception.RemoteInternalException;
import lsfusion.interop.base.exception.RemoteMessageException;
import lsfusion.interop.logics.ServerSettings;
import net.customware.gwt.dispatch.server.DefaultActionHandlerRegistry;
import net.customware.gwt.dispatch.server.Dispatch;
import net.customware.gwt.dispatch.server.InstanceActionHandlerRegistry;
import net.customware.gwt.dispatch.server.SimpleDispatch;
import net.customware.gwt.dispatch.shared.Action;
import net.customware.gwt.dispatch.shared.DispatchException;
import net.customware.gwt.dispatch.shared.Result;
import org.apache.log4j.Logger;

import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.InputStream;
import java.rmi.RemoteException;
import java.text.ParseException;

// singleton, one for whole application
public class MainDispatchServlet extends net.customware.gwt.dispatch.server.standard.AbstractStandardDispatchServlet implements org.springframework.web.HttpRequestHandler, org.springframework.beans.factory.InitializingBean, org.springframework.beans.factory.BeanNameAware {
    public final static Logger logger = Logger.getLogger(MainDispatchServlet.class);

    public MainDispatchServlet(LogicsProvider logicsProvider, NavigatorProvider navigatorProvider, FormProvider formProvider, ServletContext servletContext) {
        this.logicsProvider = logicsProvider;
        this.navigatorProvider = navigatorProvider;
        this.formProvider = formProvider;
        this.servletContext = servletContext;
    }

    protected Dispatch dispatch;
    private final LogicsProvider logicsProvider;
    private final NavigatorProvider navigatorProvider;
    private final FormProvider formProvider;
    private final ServletContext servletContext;

    private boolean useGETForGwtRPC;
    private String rpcPolicyLocation;
    private String beanName;

    public String staticImagesURL;

    protected void addHandlers(InstanceActionHandlerRegistry registry) {
        // logics
        registry.addHandler(new GenerateIDHandler(this));

        // navigator
        registry.addHandler(new CloseNavigatorHandler(this));
        registry.addHandler(new ClientPushMessagesHandler(this));
        registry.addHandler(new ContinueNavigatorActionHandler(this));
        registry.addHandler(new VoidNavigatorActionHandler(this));
        registry.addHandler(new VoidFormActionHandler(this));
        registry.addHandler(new ExecuteNavigatorActionHandler(this));
        registry.addHandler(new NavigatorControllerExecActionHandler(this));
        registry.addHandler(new NavigatorControllerEvalActionHandler(this));
        registry.addHandler(new NavigatorControllerChangeActionHandler(this));
        registry.addHandler(new ExecuteNavigatorSchedulerActionHandler(this));
        registry.addHandler(new InitializeNavigatorHandler(this));
        registry.addHandler(new NavitatorShownHandler(this));
        registry.addHandler(new LogClientExceptionActionHandler(this));
        registry.addHandler(new UpdateServiceClientInfoActionHandler(this));
        registry.addHandler(new GainedFocusHandler(this));
        registry.addHandler(new ThrowInNavigatorActionHandler(this));
        registry.addHandler(new GetRemoteNavigatorActionMessageHandler(this));
        registry.addHandler(new GetRemoteNavigatorActionMessageListHandler(this));
        registry.addHandler(new GetNavigatorAsyncValuesHandler(this));
        registry.addHandler(new InterruptNavigatorHandler(this));

        //form
        registry.addHandler(new ChangeGroupObjectHandler(this));
        registry.addHandler(new ChangePageSizeHandler(this));
        registry.addHandler(new ChangeModeHandler(this));
        registry.addHandler(new SetPropertyOrdersHandler(this));
        registry.addHandler(new CollapseGroupObjectHandler(this));
        registry.addHandler(new CollapseGroupObjectRecursiveHandler(this));
        registry.addHandler(new ContinueInvocationHandler(this));
        registry.addHandler(new ExecuteEventActionHandler(this));
        registry.addHandler(new ControllerExecActionHandler(this));
        registry.addHandler(new ControllerEvalActionHandler(this));
        registry.addHandler(new ControllerChangeActionHandler(this));
        registry.addHandler(new ExecuteFormEventActionHandler(this));
        registry.addHandler(new ExecuteNotificationHandler(this));
        registry.addHandler(new ExpandGroupObjectHandler(this));
        registry.addHandler(new ExpandGroupObjectRecursiveHandler(this));
        registry.addHandler(new GetRemoteActionMessageHandler(this));
        registry.addHandler(new CloseHandler(this));
        registry.addHandler(new GetAsyncValuesHandler(this));
        registry.addHandler(new GetPriorityAsyncValuesHandler(this));
        registry.addHandler(new GetRemoteActionMessageListHandler(this));
        registry.addHandler(new GetRemoteChangesHandler(this));
        registry.addHandler(new GetStatisticsHandler(this));
        registry.addHandler(new GroupReportHandler(this));
        registry.addHandler(new TreeGroupReportHandler(this));
        registry.addHandler(new InterruptHandler(this));
        registry.addHandler(new PasteExternalTableHandler(this));
        registry.addHandler(new PasteValueHandler(this));
        registry.addHandler(new CopyExternalTableHandler(this));
        registry.addHandler(new RefreshUPHiddenPropsActionHandler(this));
        registry.addHandler(new SaveUserPreferencesActionHandler(this));
        registry.addHandler(new ScrollToEndHandler(this));
        registry.addHandler(new SetRegularFilterHandler(this));
        registry.addHandler(new SetTabActiveHandler(this));
        registry.addHandler(new ChangePropertyActiveHandler(this));
        registry.addHandler(new SelectAllHandler(this));
        registry.addHandler(new SetUserHiddenHandler(this));
        registry.addHandler(new SetUserFiltersHandler(this));
        registry.addHandler(new ExecuteBatchHandler(this, registry));
        registry.addHandler(new ThrowInInvocationHandler(this));
        registry.addHandler(new SetViewFiltersHandler(this));
    }

    public FormProvider getFormProvider() {
        return formProvider;
    }

    public NavigatorProvider getNavigatorProvider() {
        return navigatorProvider;
    }

    public LogicsProvider getLogicsProvider() {
        return logicsProvider;
    }

    public void setUseGETForGwtRPC(boolean useGETForGwtRPC) {
        this.useGETForGwtRPC = useGETForGwtRPC;
    }

    public void setRpcPolicyLocation(String rpcPolicyLocation) {
        this.rpcPolicyLocation = rpcPolicyLocation;
    }

    @Override
    public void setBeanName(String name) {
        beanName = name;
    }

    @Override
    public void afterPropertiesSet() throws Exception {
        staticImagesURL = FileUtils.createThemedClientImages(servletContext);
        
        InstanceActionHandlerRegistry registry = new DefaultActionHandlerRegistry();
        addHandlers(registry);
        dispatch = new SimpleDispatch(registry);
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (useGETForGwtRPC && req.getParameter("payload") != null) {
            doPost(req, resp);
        }
    }

    @Override
    protected String readContent(HttpServletRequest request) throws ServletException, IOException {
        if (request.getMethod().equals("POST")) {
            return super.readContent(request);
        } else {
            return request.getParameter("payload");
        }
    }

    @Override
    protected SerializationPolicy doGetSerializationPolicy(HttpServletRequest request, String moduleBaseURL, String strongName) {
        SerializationPolicy serializationPolicy = readSerializationPolicy(request, moduleBaseURL, strongName);
        if (serializationPolicy == null) {
            String codeServerPolicyUrl = getCodeServerPolicyUrl(strongName);
            if (codeServerPolicyUrl != null)
                serializationPolicy = loadPolicyFromCodeServer(codeServerPolicyUrl);
        }

        // if we return null, gwt silently falls back to the legacy 1.3.3 policy, and then any DispatchException (which is not IsSerializable) fails to serialize,
        // so instead of the exception itself the client gets a bare HTTP 500 (which it doesn't retry and shows as an unknown error)
        if (serializationPolicy == null)
            throw new IncompatibleRemoteServiceException("serialization policy '" + strongName + "' for module '" + moduleBaseURL + "' was not found, the client is running an outdated version and has to be reloaded");

        return serializationPolicy;
    }

    private SerializationPolicy readSerializationPolicy(HttpServletRequest request, String moduleBaseURL, String strongName) {
        if (rpcPolicyLocation == null) {
            return super.doGetSerializationPolicy(request, moduleBaseURL, strongName);
        } else {
            String serializationPolicyFilePath = SerializationPolicyLoader.getSerializationPolicyFileName(rpcPolicyLocation + "/" + strongName);
            // Open the RPC resource file and read its contents.
            InputStream is = getServletContext().getResourceAsStream(serializationPolicyFilePath);
            try {
                if (is != null) {
                    try {
                        return SerializationPolicyLoader.loadFromStream(is, null);
                    } catch (ParseException e) {
                        logger.error("ERROR: Failed to parse the policy file '" + serializationPolicyFilePath + "'", e);
                    } catch (IOException e) {
                        logger.error("ERROR: Could not read the policy file '" + serializationPolicyFilePath + "'", e);
                    }
                } else {
                    logger.error("ERROR: The serialization policy file '" + serializationPolicyFilePath + "' was not found.");
                }
            } finally {
                if (is != null) {
                    try {
                        is.close();
                    } catch (IOException e) {
                        // Ignore this error
                    }
                }
            }
        }
        return null;
    }

    @Override
    public void handleRequest(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        service(request, response);
    }

    @Override
    public Result execute(Action<?> action) throws DispatchException {
        try {
            try {
                return dispatch.execute(action);
            } catch (WrappedRemoteDispatchException e) {
                throw e.remoteException;
            }
        } catch (Throwable e) { // mainly AppServerNotAvailableDispatchException, but in theory can be some InvalidSessionException
            DispatchException ed = fromWebServerToWebClient(e);
            
            logException(action, ed);
            
            throw ed;
        }
    }

    // result throwable class should exist on client
    public DispatchException fromWebServerToWebClient(Throwable e) {
        if(e instanceof DispatchException) // mainly AppServerNotAvailableDispatchException, but in theory can be some InvalidSessionException
            return (DispatchException) e;
        // we need to wrap next two exceptions, otherwise they will be treated like RemoteInternalDispatchException (unknown server exception)
        DispatchException clientException;
        if(e instanceof AuthenticationException)
            clientException = new AuthenticationDispatchException(e.getMessage());
        else if(e instanceof RemoteMessageException)
            clientException = new RemoteMessageDispatchException(e.getMessage());
        else if(e instanceof RemoteException && !(ExceptionUtils.getRootCause(e) instanceof ClassNotFoundException)) // when client action goes to web, because there is no classloader like in desktop, we'll get ClassNotFoundException, and we don't want to consider it connection problem
            clientException = new RemoteRetryException(e, e instanceof SessionInvalidatedException ? 3 : ExceptionUtils.getFatalRemoteExceptionCount(e));
        else {
            boolean giveStacks = isGiveStacks();
            RemoteInternalDispatchException clientInternalException = new RemoteInternalDispatchException(ExceptionUtils.copyMessage(e), giveStacks ? RemoteInternalException.getLsfStack(e) : null, giveStacks ? RemoteInternalException.getAsyncStacks(e) : null);
            //we do it because of problem with deserialization of exception's stacktrace
            clientInternalException.javaStack = giveStacks ? RemoteInternalException.getJavaStack(e) : null;
            clientException = clientInternalException;
        }
        ExceptionUtils.copyStackTraces(e, clientException);
        return clientException;
    }

    // to a user with a login and in the development mode; the login of the web client's session is one the
    // application server has checked
    private boolean isGiveStacks() {
        if(!LSFAuthenticationToken.getAppServerToken().isAnonymous())
            return true;
        ServerSettings serverSettings = logicsProvider.getServerSettings(getRequest(), false);
        return serverSettings != null && serverSettings.inDevMode;
    }

    private void logException(Action<?> action, DispatchException e) {
        if(e instanceof RemoteRetryException)
            logRemoteRetryException(action, (RemoteRetryException) e);
        else
            logger.error("Error in LogicsAwareDispatchServlet.execute: ", e);
    }

    public ServerSettings getServerSettings(String sessionId) throws SessionInvalidatedException {
        return getNavigatorProvider().getServerSettings(sessionId);
    }

    private void logRemoteRetryException(Action<?> action, RemoteRetryException et) {
        if (!(action instanceof BaseAction) || ((BaseAction) action).logRemoteException()) {
            String actionTry = "";
            if(action instanceof BaseAction) {
                actionTry = "\n" + action + " try: " + ((BaseAction) action).requestAttempt + ", maxTries: " + et.maxTries;
            }
            logger.error("Error in LogicsAwareDispatchServlet.execute: " + actionTry, et);
        }
    }

    @Override
    public ServletContext getServletContext() {
        return servletContext;
    }

    @Override
    public String getServletName() {
        return beanName;
    }

    @Override
    protected Dispatch getDispatch() {
        return dispatch;
    }

    public String getSessionInfo() {
        return navigatorProvider.getSessionInfo();
    }

    public HttpServletRequest getRequest() {
        return getThreadLocalRequest();
    }

    @Override
    public String getRequestModuleBasePath() {
        return super.getRequestModuleBasePath();
    }
}

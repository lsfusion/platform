package lsfusion.http.provider.navigator;

import lsfusion.base.BaseUtils;
import lsfusion.base.SystemUtils;
import lsfusion.base.col.ListFact;
import lsfusion.gwt.client.base.GwtSharedUtils;
import lsfusion.gwt.server.MainDispatchServlet;
import lsfusion.http.authentication.LSFAuthenticationToken;
import lsfusion.http.controller.MainController;
import lsfusion.http.controller.RequestUtils;
import lsfusion.http.provider.SessionInvalidatedException;
import lsfusion.http.provider.logics.LogicsProviderImpl;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.connection.ComputerInfo;
import lsfusion.interop.connection.ConnectionInfo;
import lsfusion.interop.connection.UserInfo;
import lsfusion.interop.logics.LogicsSessionObject;
import lsfusion.interop.logics.ServerSettings;
import lsfusion.interop.logics.remote.RemoteLogicsInterface;
import lsfusion.interop.navigator.NavigatorInfo;
import lsfusion.interop.navigator.remote.RemoteNavigatorInterface;
import lsfusion.interop.session.SessionInfo;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import ua_parser.Client;
import ua_parser.Parser;

import javax.servlet.http.HttpServletRequest;
import java.rmi.RemoteException;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

// session scoped - one for one browser (! not tab)
public class NavigatorProviderImpl implements NavigatorProvider, DisposableBean {

    public NavigatorProviderImpl() {}

    public String servSID = GwtSharedUtils.randomString(25);

    public static ConnectionInfo getConnectionInfo(Authentication auth, HttpServletRequest request) {
        Locale clientLocale = LocaleContextHolder.getLocale();
        String hostName = request != null ? request.getRemoteHost() : SystemUtils.getLocalHostName();
        String remoteAddress = request != null ? RequestUtils.getHostAddress(request) : ((WebAuthenticationDetails) auth.getDetails()).getRemoteAddress();

        return new ConnectionInfo(new ComputerInfo(hostName, remoteAddress),
                new UserInfo(clientLocale.getLanguage(), clientLocale.getCountry(), LocaleContextHolder.getTimeZone(),
                        BaseUtils.getDatePattern(), BaseUtils.getTimePattern())
        );
    }

    public static SessionInfo getSessionInfo(HttpServletRequest request) {
        return new SessionInfo(RequestUtils.getConnectionInfo(request), MainController.getExternalRequest(ListFact.EMPTY(), request));
    }

    private static NavigatorInfo getNavigatorInfo(HttpServletRequest request) {
        String osVersion;
        String architecture;
        String processor = null;
        String userAgent = request.getHeader("User-Agent");
        if(userAgent != null) {
            Client c = new Parser().parse(userAgent);
            osVersion = c.os.family + (c.os.major != null ? (" " + c.os.major) : "");
            architecture = getArchitecture(userAgent);
        } else {
            osVersion = System.getProperty("os.name"); //server os
            architecture = System.getProperty("os.arch");
            if (osVersion.startsWith("Windows")) {
                String arch = System.getenv("PROCESSOR_ARCHITECTURE");
                String wow64Arch = System.getenv("PROCESSOR_ARCHITEW6432");
                architecture = arch.endsWith("64") || wow64Arch != null && wow64Arch.endsWith("64") ? "x64" : "x32";
            }
            processor = System.getenv("PROCESSOR_IDENTIFIER");
        }

        Integer cores = Runtime.getRuntime().availableProcessors();
        com.sun.management.OperatingSystemMXBean os = (com.sun.management.OperatingSystemMXBean)
                java.lang.management.ManagementFactory.getOperatingSystemMXBean();
        Integer physicalMemory = (int) (os.getTotalPhysicalMemorySize() / 1048576);
        Integer totalMemory = (int) (Runtime.getRuntime().totalMemory() / 1048576);
        Integer maximumMemory = (int) (Runtime.getRuntime().maxMemory() / 1048576);
        Integer freeMemory = (int) (Runtime.getRuntime().freeMemory() / 1048576);
        String javaVersion = SystemUtils.getJavaVersion() + " " + System.getProperty("sun.arch.data.model") + " bit";

//        we don't need client locale here, because it was already updated when authenticating
//        Locale clientLocale = LSFAuthenticationToken.getLocale(auth);
//        if(clientLocale == null)
//            clientLocale = Locale.getDefault(); // it's better to pass and use client locale here
//        String language = clientLocale.getLanguage();
//        String country = clientLocale.getCountry();

        return new NavigatorInfo(getSessionInfo(request), osVersion, processor, architecture, cores, physicalMemory, totalMemory,
                maximumMemory, freeMemory, javaVersion, BaseUtils.getPlatformVersion(), BaseUtils.getApiVersion());
    }

    private static String getArchitecture(String userAgent) {
        if(userAgent == null)
            return null;
        String lowerUserAgent = userAgent.toLowerCase(Locale.ROOT);
        if(hasAnyArchitectureToken(lowerUserAgent, "x86_64", "x86-64", "amd64", "em64t", "ia64", "wow64", "win64", "x64"))
            return "x64";
        if(hasAnyArchitectureToken(lowerUserAgent, "aarch64", "arm64", "arm_64"))
            return "arm64";
        if(hasAnyArchitectureToken(lowerUserAgent, "i386", "i486", "i586", "i686", "win32", "x86"))
            return "x32";
        if(hasAnyArchitectureToken(lowerUserAgent, "arm", "armv6", "armv6l", "armv7", "armv7l", "armv8", "armv8l"))
            return "arm";
        return null;
    }

    private static boolean hasAnyArchitectureToken(String userAgent, String... tokens) {
        for(String token : tokens)
            if(hasArchitectureToken(userAgent, token))
                return true;
        return false;
    }

    private static boolean hasArchitectureToken(String userAgent, String token) {
        int index = -1;
        while((index = userAgent.indexOf(token, index + 1)) >= 0) {
            int previousIndex = index - 1;
            int nextIndex = index + token.length();
            if((previousIndex < 0 || !Character.isLetterOrDigit(userAgent.charAt(previousIndex))) &&
                    (nextIndex >= userAgent.length() || !Character.isLetterOrDigit(userAgent.charAt(nextIndex))))
                return true;
        }
        return false;
    }

    // of the page opened last : required for correct Jasper report generation and for the files of the application
    private RemoteLogicsInterface remoteLogics;

    @Override
    public RemoteLogicsInterface getRemoteLogics() {
        return remoteLogics;
    }

    @Override
    public String createNavigator(LogicsSessionObject sessionObject, HttpServletRequest request) throws RemoteException {
        this.remoteLogics = sessionObject.remoteLogics;
        String sessionID = nextSessionID();
        addLogicsAndNavigatorSessionObject(sessionID, createNavigatorSessionObject(sessionObject, request));
        scheduleAbandonedCheck(currentLogicsAndNavigators, sessionID); // the short grace starts when the page is delivered
        return sessionID;
    }

    private NavigatorSessionObject createNavigatorSessionObject(LogicsSessionObject sessionObject, HttpServletRequest request) throws RemoteException {
        AuthenticationToken lsfToken = LSFAuthenticationToken.getAppServerToken();

        NavigatorInfo navigatorInfo = getNavigatorInfo(request);
        RemoteNavigatorInterface remoteNavigator = sessionObject.remoteLogics.createNavigator(lsfToken, navigatorInfo);

        ServerSettings serverSettings = LogicsProviderImpl.getServerSettings(request, false, sessionObject);
        if (serverSettings.sessionConfigTimeout > 0)
            request.getSession().setMaxInactiveInterval(serverSettings.sessionConfigTimeout);
        return new NavigatorSessionObject(remoteNavigator, serverSettings);
    }

    @Override
    public String getSessionInfo() {
        return "SESSION " + servSID + " CURRENT OPENED TABS " + currentLogicsAndNavigators.keySet();
    }

    private AtomicInteger nextSessionId = new AtomicInteger(0);
    private String nextSessionID() {
        return "session" + nextSessionId.getAndIncrement();
    }

    private final Map<String, NavigatorSessionObject> currentLogicsAndNavigators = new ConcurrentHashMap<>();

    private void addLogicsAndNavigatorSessionObject(String sessionID, NavigatorSessionObject navigatorSessionObject) {
        currentLogicsAndNavigators.put(sessionID, navigatorSessionObject);
    }

    @Override
    public NavigatorSessionObject getNavigatorSessionObject(String sessionID) throws SessionInvalidatedException {
        NavigatorSessionObject navigatorSessionObject = currentLogicsAndNavigators.get(sessionID);
        if(navigatorSessionObject == null)
            throw new SessionInvalidatedException("Navigator " + sessionID);
        return navigatorSessionObject;
    }

    @Override
    public NavigatorSessionObject createOrGetNavigatorSessionObject(String sessionID, LogicsSessionObject sessionObject, HttpServletRequest request) throws RemoteException {
        NavigatorSessionObject navigatorSessionObject = currentLogicsAndNavigators.get(sessionID);
        if(navigatorSessionObject == null) {
            navigatorSessionObject = createNavigatorSessionObject(sessionObject, request);
            addLogicsAndNavigatorSessionObject(sessionID, navigatorSessionObject);
        }
        return navigatorSessionObject;
    }

    @Override
    public void removeNavigatorSessionObject(String sessionID) throws RemoteException {
        MainDispatchServlet.logger.error("Removing navigator " + sessionID + "...");
        removeNavigatorSessionObject(currentLogicsAndNavigators, sessionID);
    }

    // the /main page has been built for this navigator, so from now the client can actually answer: give it the
    // ordinary grace to send InitializeNavigator. Until then only the long abandoned-check from createNavigator is
    // pending, which is what keeps a slow page build (a big .jsx transform) from reaping a client that has not even
    // received the page yet
    public void setNavigatorPrepared(String sessionId, boolean isPrefetch) {
        scheduleCheckInitialized(currentLogicsAndNavigators, sessionId, isPrefetch);
    }

    private static final long INIT_GRACE = 1; // minutes the client has to send InitializeNavigator once it has the page
    private static final long PREFETCH_GRACE = 5; // google has a 5 minutes prefetch grace period
    // a navigator whose page is never delivered - the request failed, or it is the orphan a retried runRequest left
    // behind, whose id the caller never got - is cleaned up by this one instead
    private static final long ABANDONED_GRACE = 10;
    private static final ScheduledExecutorService checkInitializedExecutor = Executors.newScheduledThreadPool(5);
    private static void scheduleAbandonedCheck(Map<String, NavigatorSessionObject> currentLogicsAndNavigators, String sessionId) {
        checkInitializedExecutor.schedule(() -> checkInitialized(currentLogicsAndNavigators, sessionId, 1), ABANDONED_GRACE, TimeUnit.MINUTES);
    }
    private static void scheduleCheckInitialized(Map<String, NavigatorSessionObject> currentLogicsAndNavigators, String sessionId, boolean isPrefetch) {
        checkInitializedExecutor.schedule(() -> checkInitialized(currentLogicsAndNavigators, sessionId, 1), INIT_GRACE, TimeUnit.MINUTES);
        if(isPrefetch)
            checkInitializedExecutor.schedule(() -> checkInitialized(currentLogicsAndNavigators, sessionId, 2), PREFETCH_GRACE, TimeUnit.MINUTES);
    }

    private static void checkInitialized(Map<String, NavigatorSessionObject> currentLogicsAndNavigators, String sessionId, int status) {
        try {
            NavigatorSessionObject navigatorSessionObject = currentLogicsAndNavigators.get(sessionId);
            if(navigatorSessionObject != null && navigatorSessionObject.initialized < status)
                removeNavigatorSessionObject(currentLogicsAndNavigators, sessionId);
        } catch (Exception e) {
        }
    }

    private static void removeNavigatorSessionObject(Map<String, NavigatorSessionObject> currentLogicsAndNavigators, String sessionID) throws RemoteException {
        NavigatorSessionObject navigatorSessionObject = currentLogicsAndNavigators.remove(sessionID);
        navigatorSessionObject.remoteNavigator.close();
    }

    @Override
    public ServerSettings getServerSettings(String sessionID) throws SessionInvalidatedException {
        return getNavigatorSessionObject(sessionID).serverSettings;
    }

    @Override
    public void destroy() throws Exception {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        MainDispatchServlet.logger.error("Destroying navigator for user " + (auth == null ? "UNKNOWN" : auth.getName()) + "...");

        for(NavigatorSessionObject navigatorSessionObject : currentLogicsAndNavigators.values())
            navigatorSessionObject.remoteNavigator.close();
    }
}

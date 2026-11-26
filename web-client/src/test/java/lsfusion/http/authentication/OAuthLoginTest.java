package lsfusion.http.authentication;

import com.google.common.base.Throwables;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import lsfusion.gwt.client.base.exception.AppServerNotAvailableDispatchException;
import lsfusion.http.provider.logics.LogicsProvider;
import lsfusion.interop.base.exception.LoginException;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.logics.LogicsConnection;
import lsfusion.interop.logics.LogicsRunnable;
import lsfusion.interop.logics.LogicsSessionObject;
import lsfusion.interop.logics.remote.RemoteLogicsInterface;
import org.junit.AfterClass;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.web.filter.RequestContextFilter;
import org.springframework.web.util.UriComponentsBuilder;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

import static lsfusion.http.Fakes.fake;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

// The web server's OAuth login as security-config.xml declares it, with a provider and an application server of the
// test's own: the application server gives its client of the provider - a path of an HTTP server answering the token and
// the user's info -, and takes a login that comes to it with a token named after it, refuses it, or is not available
public class OAuthLoginTest {

    private static final String FILE = "/file/static/a.js"; // needs a login
    private static final String OWN = "own";
    private static final RuntimeException NOT_AVAILABLE = new RuntimeException();

    private enum Login {TAKEN, REFUSED, NOT_AVAILABLE}

    private static HttpServer providers;
    private static String providersUrl;

    private Filter security;
    private Login login = Login.TAKEN; // what the application server does with a login
    private MockHttpServletResponse redirectResponse; // what the provider's redirect back is answered with
    private Exception redirectError; // or what it ends with

    @BeforeClass
    public static void startProviders() throws IOException {
        InetAddress address = InetAddress.getByName("127.0.0.1");
        providers = HttpServer.create(new InetSocketAddress(address, 0), 0);
        providers.createContext("/" + OWN + "/token", exchange -> answer(exchange, "{\"access_token\":\"a\",\"token_type\":\"bearer\",\"expires_in\":60}"));
        providers.createContext("/" + OWN + "/user", exchange -> answer(exchange, "{\"id\":\"1\"}"));
        providers.start();
        providersUrl = "http://" + address.getHostAddress() + ":" + providers.getAddress().getPort();
    }

    @AfterClass
    public static void stopProviders() {
        providers.stop(0);
    }

    @Before
    public void startWebServer() {
        security = ApiSecurityTest.loadSecurity(applicationServers());
    }

    @Test
    public void aLoginTheApplicationServerTakesLogsTheSessionIn() throws Exception {
        MockHttpSession session = login();
        assertNull(redirectError);
        assertEquals(OWN, reach(FILE, session));
    }

    @Test
    public void aLoginTheApplicationServerRefusesLeavesTheSessionLoggedOut() throws Exception {
        login = Login.REFUSED;
        MockHttpSession session = login();
        assertNull(redirectError);
        assertEquals("/login", UriComponentsBuilder.fromUriString(redirectResponse.getRedirectedUrl()).build().getPath());
        assertEquals("refused", ((Exception) session.getAttribute("SPRING_SECURITY_LAST_EXCEPTION")).getMessage());
        assertNull(reach(FILE, session));
    }

    @Test
    public void aLoginWhileTheApplicationServerIsNotAvailableLeavesTheSessionLoggedOut() throws Exception {
        login = Login.NOT_AVAILABLE;
        MockHttpSession session = login();
        assertTrue(Throwables.getRootCause(redirectError) instanceof AppServerNotAvailableDispatchException);
        assertNull(reach(FILE, session));
    }

    // the provider's login, from the login page's link to the provider's redirect back; the session the browser has after it
    private MockHttpSession login() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String state = URLDecoder.decode(UriComponentsBuilder.fromUriString(authorize(session)).build().getQueryParams().getFirst("state"), StandardCharsets.UTF_8.name());

        MockHttpServletRequest redirect = request("/login/oauth2/code/test", "code=c&state=" + state, session);
        redirectResponse = new MockHttpServletResponse();
        try {
            filter(redirect, redirectResponse, (request, response) -> {});
        } catch (Exception e) {
            redirectError = e;
        }
        return (MockHttpSession) redirect.getSession(false);
    }

    // where the login page's link sends the browser
    private String authorize(MockHttpSession session) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter(request("/oauth2/authorization/test", null, session), response, (request, chainResponse) -> {});
        return response.getRedirectedUrl();
    }

    // the token the request reaches its handler with, null if it does not reach it
    private String reach(String path, MockHttpSession session) throws Exception {
        String[] token = new String[1];
        filter(request(path, null, session), new MockHttpServletResponse(), (request, response) -> token[0] = LSFAuthenticationToken.getAppServerToken().string);
        return token[0];
    }

    // the web server's filters a request goes through before its handler, as web.xml declares them
    private void filter(MockHttpServletRequest request, HttpServletResponse response, FilterChain handler) throws Exception {
        new RequestContextFilter().doFilter(request, response, (filtered, filteredResponse) -> security.doFilter(filtered, filteredResponse, handler));
    }

    private static MockHttpServletRequest request(String path, String query, MockHttpSession session) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setServletPath(path);
        if (query != null) {
            request.setQueryString(query);
            for (String parameter : query.split("&")) {
                String[] nameValue = parameter.split("=", 2);
                request.addParameter(nameValue[0], nameValue[1]);
            }
        }
        request.setSession(session);
        return request;
    }

    private static void answer(HttpExchange exchange, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(body);
        }
    }

    // the application server every call goes to
    private LogicsProvider applicationServers() {
        LogicsSessionObject own = applicationServer(OWN);
        return (LogicsProvider) Proxy.newProxyInstance(LogicsProvider.class.getClassLoader(), new Class[]{LogicsProvider.class}, (proxy, method, args) -> {
            if (!method.getName().equals("runRequest"))
                return null;
            try {
                return ((LogicsRunnable<?>) args[args.length - 1]).run(own, false);
            } catch (RuntimeException e) {
                if (e == NOT_AVAILABLE)
                    throw new AppServerNotAvailableDispatchException("Application server is not available");
                throw e;
            }
        });
    }

    private LogicsSessionObject applicationServer(String name) {
        String provider = providersUrl + "/" + name;
        String clients = "[{\"id\":\"test\",\"clientId\":\"client\",\"clientSecret\":\"secret\",\"clientAuthenticationMethod\":\"basic\",\"scope\":\"user\"," +
                "\"authorizationUri\":\"" + provider + "/authorize\",\"tokenUri\":\"" + provider + "/token\",\"userInfoUri\":\"" + provider + "/user\"," +
                "\"userNameAttributeName\":\"id\",\"clientName\":\"Test\"}]";
        RemoteLogicsInterface remoteLogics = fake(RemoteLogicsInterface.class, (method, args) -> {
            switch (method) {
                case "getClientCredentials": return clients;
                case "authenticateUser":
                    switch (login) {
                        case REFUSED: throw new LoginException("refused");
                        case NOT_AVAILABLE: throw NOT_AVAILABLE;
                        default: return new AuthenticationToken(name);
                    }
                default: return null;
            }
        });
        return new LogicsSessionObject(remoteLogics, new LogicsConnection(name, 7652, "default"));
    }
}

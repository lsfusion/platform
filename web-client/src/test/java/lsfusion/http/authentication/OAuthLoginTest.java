package lsfusion.http.authentication;

import com.google.common.base.Throwables;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import lsfusion.gwt.client.base.exception.AppServerNotAvailableDispatchException;
import lsfusion.http.provider.logics.LogicsProvider;
import lsfusion.interop.base.exception.LoginException;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.connection.authentication.OAuth2Authentication;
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
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.web.filter.RequestContextFilter;
import org.springframework.web.util.UriComponentsBuilder;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static lsfusion.http.Fakes.fake;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

// The web server's OAuth login as security-config.xml declares it, with providers and application servers of the test's
// own: the web server's own application server and another one a request names by its parameters, each with a client of a
// provider of its own - a path of an HTTP server answering the token and the user's info -, taking a login that comes to
// it with a token that names both, refusing it, or not available
public class OAuthLoginTest {

    private static final String FILE = "/file/static/a.js"; // needs a login
    private static final String OWN = "own", OTHER = "other";
    private static final String OTHER_SERVER = "host=other&port=7653&exportName=other"; // the parameters naming it
    private static final RuntimeException NOT_AVAILABLE = new RuntimeException();

    private enum Login {TAKEN, REFUSED, NOT_AVAILABLE}

    private static HttpServer providers;
    private static String providersUrl;
    private static volatile String provider; // whose provider the last login went to

    private Filter security;
    private Login login = Login.TAKEN; // what the application servers do with a login
    private final List<String> clientReads = new ArrayList<>(); // the application servers asked for their clients
    private MockHttpServletResponse redirectResponse; // what the provider's redirect back is answered with
    private Exception redirectError; // or what it ends with

    @BeforeClass
    public static void startProviders() throws IOException {
        InetAddress address = InetAddress.getByName("127.0.0.1");
        providers = HttpServer.create(new InetSocketAddress(address, 0), 0);
        for (String server : new String[]{OWN, OTHER}) {
            providers.createContext("/" + server + "/token", exchange -> answer(exchange, "{\"access_token\":\"a\",\"token_type\":\"bearer\",\"expires_in\":60}"));
            providers.createContext("/" + server + "/user", exchange -> {
                provider = server;
                answer(exchange, "{\"" + server + "_id\":\"1\"}");
            });
        }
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
        assertTaken(OWN, "/main", login(null));
        assertTaken(OTHER, "/main?" + OTHER_SERVER, login(OTHER_SERVER));
    }

    @Test
    public void aLoginTheApplicationServerRefusesLeavesTheSessionLoggedOut() throws Exception {
        login = Login.REFUSED;
        assertFailed("refused", "/login", login(null));
        assertFailed("refused", "/login?" + OTHER_SERVER, login(OTHER_SERVER));
    }

    @Test
    public void aLoginWhileTheApplicationServerIsNotAvailableLeavesTheSessionLoggedOut() throws Exception {
        login = Login.NOT_AVAILABLE;
        MockHttpSession session = login(null);
        assertTrue(Throwables.getRootCause(redirectError) instanceof AppServerNotAvailableDispatchException);
        assertNull(reach(FILE, session));
    }

    // the logins of two tabs, each back with the parameters of the application server of the other one
    @Test
    public void aLoginStaysWithTheApplicationServerItStartedOn() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String own = start(null, session), other = start(OTHER_SERVER, session);
        session = redirect("code=c&state=" + own + "&" + OTHER_SERVER, session);
        assertTaken(OWN, "/main", session);
        assertTaken(OTHER, "/main?" + OTHER_SERVER, redirect("code=c&state=" + other + "&host=own", session));
    }

    @Test
    public void aLoginTheProviderRefusesReturnsToTheLoginPageItStartedOn() throws Exception {
        MockHttpSession session = new MockHttpSession();
        assertFailed("[authorization_request_not_found] ", "/login", redirect("error=access_denied&state=unknown&" + OTHER_SERVER, session));
        assertFailed("[access_denied] ", "/login?" + OTHER_SERVER, redirect("error=access_denied&state=" + start(OTHER_SERVER, session) + "&host=own", session));
    }

    @Test
    public void aLoginReturnsToTheRequestItWasNeededFor() throws Exception {
        MockHttpSession session = new MockHttpSession();
        filter(request("/main", OTHER_SERVER + "&x=1", session), new MockHttpServletResponse(), (request, response) -> {});
        String redirect = "code=c&state=" + start(OTHER_SERVER, session);
        session = redirect(redirect, session);
        assertTaken(OTHER, "/main?" + OTHER_SERVER + "&x=1", session);
        // the same redirect back once more, its login over
        assertFailed("[authorization_request_not_found] ", "/main?" + OTHER_SERVER + "&x=1", redirect(redirect, session));
    }

    // from the login page OAuthAuthorizeHandler sends to
    @Test
    public void aLoginReturnsToTheConsentPageItWasNeededFor() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String state = start(OTHER_SERVER + "&returnTo=/oauth/authorize?client_id=x", session);
        assertTaken(OTHER, "/oauth/authorize?client_id=x", redirect("code=c&state=" + state, session));
    }

    @Test
    public void theClientsOfAnApplicationServerAreReadOnce() throws Exception {
        for (String server : new String[]{null, OTHER_SERVER, null, OTHER_SERVER})
            login(server);
        assertEquals(Arrays.asList(OWN, OTHER), clientReads);
    }

    @Test
    public void clientsOfOneIdHaveTheirOwnIdTokenDecoders() {
        LSFClientRegistrationRepository clients = new LSFClientRegistrationRepository(null);
        ClientRegistration own = oidcClient(OWN);
        JwtDecoder decoder = clients.createDecoder(own);
        assertSame(decoder, clients.createDecoder(own));
        assertNotSame(decoder, clients.createDecoder(oidcClient(OTHER)));
    }

    private static ClientRegistration oidcClient(String clientId) {
        return ClientRegistration.withRegistrationId("google").clientId(clientId).authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUriTemplate("{baseUrl}/{action}/oauth2/code/{registrationId}").authorizationUri("https://oauth.test/authorize")
                .tokenUri("https://oauth.test/token").jwkSetUri("https://oauth.test/jwks").build();
    }

    private void assertTaken(String server, String url, MockHttpSession session) throws Exception {
        assertNull(redirectError);
        assertEquals(server, provider);
        assertEquals(url, redirectResponse.getRedirectedUrl());
        assertEquals(server + " takes test:1", reach(FILE, session));
    }

    private void assertFailed(String error, String url, MockHttpSession session) throws Exception {
        assertNull(redirectError);
        assertEquals(error, ((Exception) session.getAttribute("SPRING_SECURITY_LAST_EXCEPTION")).getMessage());
        assertEquals(url, redirectResponse.getRedirectedUrl());
        assertNull(reach(FILE, session));
    }

    // the provider's login, from the link of the login page with the query to the provider's redirect back; the session the
    // browser has after it
    private MockHttpSession login(String query) throws Exception {
        MockHttpSession session = new MockHttpSession();
        return redirect("code=c&state=" + start(query, session), session);
    }

    // the state the login page's link sends the browser to the provider with
    private String start(String query, MockHttpSession session) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter(request("/oauth2/authorization/test", query, session), response, (request, chainResponse) -> {});
        assertTrue(response.getRedirectedUrl().startsWith(providersUrl + "/" + (query == null ? OWN : OTHER) + "/authorize?"));
        return URLDecoder.decode(UriComponentsBuilder.fromUriString(response.getRedirectedUrl()).build().getQueryParams().getFirst("state"), StandardCharsets.UTF_8.name());
    }

    private MockHttpSession redirect(String query, MockHttpSession session) throws Exception {
        MockHttpServletRequest redirect = request("/login/oauth2/code/test", query, session);
        redirectResponse = new MockHttpServletResponse();
        redirectError = null;
        provider = null;
        try {
            filter(redirect, redirectResponse, (request, response) -> {});
        } catch (Exception e) {
            redirectError = e;
        }
        return (MockHttpSession) redirect.getSession(false);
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

    // the application server a call goes to: the web server's own one, or the one the request names
    private LogicsProvider applicationServers() {
        LogicsSessionObject own = applicationServer(OWN), other = applicationServer(OTHER);
        return (LogicsProvider) Proxy.newProxyInstance(LogicsProvider.class.getClassLoader(), new Class[]{LogicsProvider.class}, (proxy, method, args) -> {
            if (!method.getName().equals("runRequest"))
                return null;
            HttpServletRequest request = (HttpServletRequest) args[0];
            String server = "host=" + request.getParameter("host") + "&port=" + request.getParameter("port") + "&exportName=" + request.getParameter("exportName");
            try {
                return ((LogicsRunnable<?>) args[1]).run(server.equals(OTHER_SERVER) ? other : own, false);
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
                "\"userNameAttributeName\":\"" + name + "_id\",\"clientName\":\"Test\"}]";
        RemoteLogicsInterface remoteLogics = fake(RemoteLogicsInterface.class, (method, args) -> {
            switch (method) {
                case "getClientCredentials":
                    clientReads.add(name);
                    return clients;
                case "authenticateUser":
                    switch (login) {
                        case REFUSED: throw new LoginException("refused");
                        case NOT_AVAILABLE: throw NOT_AVAILABLE;
                        default: return new AuthenticationToken(name + " takes " + ((OAuth2Authentication) args[0]).getUserName());
                    }
                default: return null;
            }
        });
        return new LogicsSessionObject(remoteLogics, new LogicsConnection(name, 7652, "default"));
    }
}

package lsfusion.tests;

import lsfusion.base.remote.RMIUtils;
import lsfusion.interop.action.ClientAction;
import lsfusion.interop.action.ConfirmClientAction;
import lsfusion.interop.action.ControllerCallbackClientAction;
import lsfusion.interop.action.ControllerExceptionClientAction;
import lsfusion.interop.action.ControllerResultClientAction;
import lsfusion.interop.action.FormClientAction;
import lsfusion.interop.action.MessageClientAction;
import lsfusion.interop.action.ServerResponse;
import lsfusion.interop.base.exception.AuthenticationException;
import lsfusion.interop.base.exception.LoginException;
import lsfusion.interop.base.exception.RemoteInternalException;
import lsfusion.interop.base.remote.RemoteRequestInterface;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.connection.authentication.OAuth2Authentication;
import lsfusion.interop.form.remote.RemoteFormInterface;
import lsfusion.interop.logics.LogicsSessionObject;
import lsfusion.interop.logics.remote.RemoteLogicsInterface;
import lsfusion.interop.logics.remote.RemoteLogicsLoaderInterface;
import lsfusion.interop.navigator.LifecycleMessage;
import lsfusion.interop.navigator.PushMessage;
import lsfusion.interop.navigator.remote.ClientCallBackInterface;
import lsfusion.interop.navigator.remote.RemoteNavigatorInterface;
import lsfusion.interop.session.ExternalRequest;
import lsfusion.interop.session.ExternalResponse;
import lsfusion.interop.session.ResultExternalResponse;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Assert;
import org.junit.BeforeClass;
import org.junit.Test;

import javax.swing.JOptionPane;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.FutureTask;

/** The calls the platform itself makes through the external API - its web client, its desktop client, the messengers'
 *  webhooks - on the server of DefaultApiIT, which lets the API in only for what an action opens by its annotations
 *  (enableAPI=0, the default): what is called before a login is opened by @@noauth, what a logged in user calls by
 *  @@api. A call the API refused would fail here, where the web client takes a refusal of some of them for an empty
 *  answer. Also the first login of an OAuth provider's user while registration is switched off, whom the
 *  navigator's settings give the web agent's token, how a navigator runs an action a client names, the threads a client
 *  runs, and the addresses the platform signs, which are let in with no login. */
public class ExternalApiDisabledIT {

    private static int httpPort, rmiPort;

    @BeforeClass
    public static void startServer() throws Exception {
        DefaultApiIT.start();
        httpPort = DefaultApiIT.httpPort;
        rmiPort = DefaultApiIT.rmiPort;
    }

    // what is called with no user logged in, each by whom : every one of them is run, though an anonymous call of an
    // action that is not opened to it is refused here
    @Test
    public void theCallsBeforeALoginRun() throws Exception {
        // the login page, the registration, password and two-factor pages, before they are drawn
        noauth("Service.getServerSettings[]", "");
        // the password pages : a reset of a user that does not exist, a change by a token that was never given. The web
        // client names the actions that take its json with their signature
        noauth("Authentication.resetPassword[JSONFILE]", "[{\"userNameOrEmail\":\"eadNobody\"}]");
        noauth("Authentication.changePassword[JSONFILE]", "[{\"token\":\"eadNoToken\",\"newPassword\":\"eadPassword1\"}]");
        // the two-factor page, for a user that does not exist
        noauth("Authentication.send2FACode[JSONFILE]", "[{\"username\":\"eadNobody\"}]");
        noauth("Authentication.verify2FACode[JSONFILE]", "[{\"username\":\"eadNobody\",\"code\":\"000000\"}]");
        // the link to the desktop client the login page shows, which the browser follows with no login : its Last-Modified
        // is an HTTP date, whatever the language of the server
        HttpResponse<String> jnlp = post("Security.generateJnlp&p=800m", "");
        Assert.assertEquals(jnlp.body(), 200, jnlp.statusCode());
        DateTimeFormatter.RFC_1123_DATE_TIME.parse(jnlp.headers().firstValue("Last-Modified").orElseThrow());
        // the navigator's settings : asked after the login, though anyone may ask them
        noauth("Service.getClientSettings[]", "");
        noauth("Service.getInitSettings[]", "");
        // the messengers' webhooks, with events of no bot this server has : without the secret of a bot's address the
        // webhook itself answers 403, all but Viber's check of an address it registers
        noauth("Viber.webHookViber", "{\"event\":\"webhook\"}");
        refusedByAction("Telegram.webHookTelegram", "{\"update_id\":1}");
        refusedByAction("Skype.webHookSkype", "{\"action\":\"eadNone\"}");
        refusedByAction("Whatsapp.webHookWhatsapp", "{\"entry\":[]}");
    }

    // what the registration page sends is refused on a new database, and a user registered once an administrator switches
    // registration on gets what a logged in user calls : by @@api, and only that
    @Test
    public void aRegisteredUserGetsTheCallsOfALoggedInUser() throws Exception {
        String user = "[{\"login\":\"eadRegistered\",\"password\":\"eadPassword1\",\"firstName\":\"First\",\"lastName\":\"Last\",\"email\":\"ead@example.com\"}]";
        JSONObject refusal = new JSONObject(noauth("Authentication.registerUser[JSONFILE]", user));
        Assert.assertTrue(refusal.toString(), refusal.has("error") && !refusal.has("success"));

        noauth("HttpRegistration.hrEnable", "");
        try {
            // a login with a colon is not registered
            JSONObject colon = new JSONObject(noauth("Authentication.registerUser[JSONFILE]", user.replace("eadRegistered", "ead:Registered")));
            Assert.assertTrue(colon.toString(), colon.has("error") && !colon.has("success"));

            JSONObject registered = new JSONObject(noauth("Authentication.registerUser[JSONFILE]", user));
            Assert.assertTrue(registered.toString(), registered.has("success") && !registered.has("error"));

            String basic = "Basic " + Base64.getEncoder().encodeToString("eadRegistered:eadPassword1".getBytes(StandardCharsets.UTF_8));
            // the token an integration logs in with
            String token = call("Authentication.getAuthToken", "", "Authorization", basic);
            Assert.assertFalse(token, token.isEmpty());
            // what the web client asks right after the login, by the token
            new JSONObject(call("Authentication.getCurrentUserLocale", "", "Authorization", "Bearer " + token));

            HttpResponse<String> anonymous = post("Authentication.getAuthToken", "");
            Assert.assertEquals(anonymous.body(), 401, anonymous.statusCode());
            // actions that are not opened to the API, for the same user : one of the test logics, one with @@nopolicy, which
            // opens nothing alone, and the one that gives any resource
            for (String action : new String[]{"HttpRegistration.hrNotOpened", "HttpRoleSettings.hrsNoPolicy", "Utils.getResource&p=HttpRegistration.lsf"}) {
                HttpResponse<String> closed = post(action, "", "Authorization", "Bearer " + token);
                Assert.assertTrue(action + ": " + closed.statusCode() + " " + closed.body(), closed.statusCode() == 403 && closed.body().contains("Api is disabled"));
            }
        } finally {
            noauth("HttpRegistration.hrDisable", "");
        }
    }

    // what the web client asks for a page's address file/<path> : a file of the folder web, and nothing outside of it
    @Test
    public void onlyAFileOfTheFolderWebIsGiven() throws Exception {
        String file = "react/react.production.min.js", session = "&session=eadWebFile";
        for (String path : new String[]{"", "react/missing.js", "react.production.min.js", "HttpRegistration.lsf", "../integration/HttpRegistration.lsf", "./ui/star.css", "ui//star.css",
                "ui", "react"}) { // folders, on a disk and in a jar
            HttpResponse<String> given = webFile(file + session);
            Assert.assertEquals(given.body(), 200, given.statusCode());
            Assert.assertTrue(given.body(), given.body().contains("React"));
            Assert.assertEquals(Collections.singletonList("public, max-age=86400"), given.headers().allValues("Cache-Control"));
            Assert.assertEquals(Collections.singletonList("inline"), given.headers().allValues("Content-Disposition"));

            // nor the file of the call before in the same session
            for (String refusedPath : new String[]{path, path + session}) {
                HttpResponse<String> refused = webFile(refusedPath);
                Assert.assertEquals(refusedPath, 200, refused.statusCode());
                Assert.assertEquals(refusedPath, "", refused.body());
            }
        }
        webFile(file + session + "_close");
        Assert.assertTrue(webFile("ui/star.css").body().contains("star.png")); // in a folder, not in a jar
    }

    private static HttpResponse<String> webFile(String path) throws Exception {
        return post("Utils.getWebFile&path=" + path, "");
    }

    // the web client logs a user of an OAuth provider in by the server's authenticateUser : the first login of such a user
    // registers them, and while registration is switched off it is refused, with no user created - until an
    // administrator switches it on, and again once it is switched off
    @Test
    public void theFirstOAuthLoginIsRefusedWhileRegistrationIsDisabled() throws Exception {
        RemoteLogicsInterface logics = logics();
        String userName = "eadProvider:eadOAuth";
        OAuth2Authentication login = oauthLogin(userName, "eadoauth@example.com");
        assertRefused(logics, login);

        noauth("HttpRegistration.hrEnable", "");
        try {
            // right after the switch : the refused login left the disabled flag kept by the server, and the switch's
            // apply has to drop it, with no wait for the periodic drop
            AuthenticationToken token = logics.authenticateUser(login);
            Assert.assertFalse(token.isAnonymous());
            Assert.assertTrue(userExists(userName));
            // what the web client asks right after the login, by the token
            new JSONObject(call("Authentication.getCurrentUserLocale", "", "Authorization", "Bearer " + token.string));
        } finally {
            noauth("HttpRegistration.hrDisable", "");
        }

        // right after the switch off : the login above left the server keeping the value that let registration in
        assertRefused(logics, oauthLogin("eadProvider:eadOAuthLater", "eadoauthlater@example.com"));
    }

    // an OAuth login finds an existing user by its e-mail, and writes its e-mail to a user, only when the provider
    // confirms it : by email_verified = true, or by the provider's emailVerified setting when no email_verified is sent
    @Test
    public void anOAuthLoginFindsAUserByItsEMailOnlyWhenTheProviderVerifiesIt() throws Exception {
        RemoteLogicsInterface logics = logics();
        String localUser = "eadEmailLocal";
        String email = "eademail@example.com";
        noauth("LockedUser.luNewUser&p=" + localUser, "");
        Assert.assertEquals(email, noauth("LockedUser.luSetEmail&p=" + localUser + "&p=" + email, ""));

        assertRefused(logics, oauthLogin("eadProvider:eadVerifyNone", email));

        AuthenticationToken byAttr = logics.authenticateUser(oauthLogin("eadProvider:eadVerifyTrue", email, Boolean.TRUE));
        Assert.assertEquals(localUser, call("LockedUser.luLogin", "", "Authorization", "Bearer " + byAttr.string));
        Assert.assertFalse(userExists("eadProvider:eadVerifyTrue"));

        // email_verified is of the email attribute, not of Yandex's default_email
        Map<String, Object> defaultEmail = new HashMap<>();
        defaultEmail.put("default_email", email);
        defaultEmail.put("email_verified", Boolean.TRUE);
        assertRefused(logics, new OAuth2Authentication("eadProvider:eadVerifyDefault", "eadProvider", "secretKey", defaultEmail));

        noauth("HttpRegistration.hrEmailVerified&p=eadProvider&p=true", "");
        try {
            assertRefused(logics, oauthLogin("eadProvider:eadVerifyFalse", email, Boolean.FALSE));

            AuthenticationToken byProvider = logics.authenticateUser(oauthLogin("eadProvider:eadVerifyProvider", email));
            Assert.assertEquals(localUser, call("LockedUser.luLogin", "", "Authorization", "Bearer " + byProvider.string));
            Assert.assertFalse(userExists("eadProvider:eadVerifyProvider"));
        } finally {
            noauth("HttpRegistration.hrEmailVerified&p=eadProvider", "");
        }

        noauth("HttpRegistration.hrEnable", "");
        try {
            String unverifiedNew = "eadProvider:eadVerifyNew";
            AuthenticationToken created = logics.authenticateUser(oauthLogin(unverifiedNew, email));
            Assert.assertEquals(unverifiedNew, call("LockedUser.luLogin", "", "Authorization", "Bearer " + created.string));
            Assert.assertEquals("none", noauth("HttpRegistration.hrEmail&p=" + unverifiedNew, ""));

            String verifiedNew = "eadProvider:eadVerifyNewTrue", verifiedEmail = "eadverifynew@example.com";
            logics.authenticateUser(oauthLogin(verifiedNew, verifiedEmail, Boolean.TRUE));
            Assert.assertEquals(verifiedEmail, noauth("HttpRegistration.hrEmail&p=" + verifiedNew, ""));
        } finally {
            noauth("HttpRegistration.hrDisable", "");
        }
    }

    // an OAuth login does not find a user by an e-mail given at the registration, or by the user itself later, until an
    // administrator clears the flag of the user. One a provider or another user gave is found at once
    @Test
    public void anOAuthLoginFindsNoUserByAnUnverifiedEMail() throws Exception {
        RemoteLogicsInterface logics = logics();
        String provider = "eadProvider:eadUnverified", user = "eadUnverified", email = "eadunverified@example.com", nextEmail = "eadunverifiednext@example.com";
        String admin = noauth("HttpRoleSettings.hrsUser&p=eadUnverifiedAdmin", ""), byUserEmail = "eadunverifiedbyuser@example.com";
        String byProvider = "eadProvider:eadUnverifiedByProvider", byProviderEmail = "eadunverifiedbyprovider@example.com";
        noauth("HttpRegistration.hrEnable", "");
        try {
            register(user, email);
            register("eadUnverifiedByUser", byUserEmail, "Authorization", "Bearer " + admin);
            logics.authenticateUser(oauthLogin(byProvider, byProviderEmail, Boolean.TRUE));
        } finally {
            noauth("HttpRegistration.hrDisable", "");
        }
        assertRefused(logics, oauthLogin(provider, email, Boolean.TRUE));
        assertRefused(logics, oauthLogin(provider, byUserEmail, Boolean.TRUE));
        assertFinds(logics, provider, byProvider, byProviderEmail);

        noauth("HttpRegistration.hrVerifyEmail&p=" + user, "");
        String token = assertFinds(logics, provider, user, email);

        setEmail(user, nextEmail, token);
        assertRefused(logics, oauthLogin(provider, nextEmail, Boolean.TRUE));

        setEmail(user, email, admin);
        assertFinds(logics, provider, user, email);
    }

    private static void register(String login, String email, String... headers) throws Exception {
        JSONObject registered = new JSONObject(call("Authentication.registerUser[JSONFILE]",
                "[{\"login\":\"" + login + "\",\"password\":\"eadPassword1\",\"email\":\"" + email + "\"}]", headers));
        Assert.assertTrue(registered.toString(), registered.has("success"));
    }

    // the OAuth login finds the user : the token of the user
    private static String assertFinds(RemoteLogicsInterface logics, String provider, String user, String email) throws Exception {
        String token = logics.authenticateUser(oauthLogin(provider, email, Boolean.TRUE)).string;
        Assert.assertEquals(user, call("LockedUser.luLogin", "", "Authorization", "Bearer " + token));
        return token;
    }

    // gives the user an e-mail by the call of the token's user
    private static void setEmail(String user, String email, String token) throws Exception {
        call("HttpRegistration.hrSetEmail&p=" + user + "&p=" + email, "", "Authorization", "Bearer " + token);
    }

    // the navigator's settings give the web agent's token to an authenticated call, by the navigator the web client
    // reads them with and by the API, and not to a call made without a login : neither by the API nor by a navigator,
    // once the UI is open to anonymous access
    @Test
    public void theWebAgentTokenIsGivenOnlyToAnAuthenticatedCall() throws Exception {
        String agentToken = noauth("HttpClientSettings.hcsAgentToken", "");
        Assert.assertFalse(agentToken.isEmpty());

        String userToken = noauth("HttpRoleSettings.hrsUser&p=eadAgentUser", "");
        Assert.assertEquals(agentToken, navigatorAgentToken(new AuthenticationToken(userToken)));
        Assert.assertEquals(agentToken, new JSONObject(call("Service.getClientSettings[]", "", "Authorization", "Bearer " + userToken)).optString("webAgentToken"));

        Assert.assertEquals("", new JSONObject(noauth("Service.getClientSettings[]", "")).optString("webAgentToken"));
        noauth("HttpClientSettings.hcsEnableUI&p=2", "");
        try {
            Assert.assertNull(navigatorAgentToken(AuthenticationToken.ANONYMOUS));
        } finally {
            noauth("HttpClientSettings.hcsEnableUI", "");
        }
    }

    // the desktop client asks which of the logins its login dialog keeps are of users that can log in : after the login,
    // by the token of the user logged in. A call with no login is refused alike for a login that exists and for one
    // that does not
    @Test
    public void theSavedLoginsAreSyncedOnlyAfterALogin() throws Exception {
        HttpResponse<String> existing = post("Authentication.syncUsers&p=eadComputer", savedLogins("admin"));
        HttpResponse<String> missing = post("Authentication.syncUsers&p=eadComputer", savedLogins("eadNobody"));
        Assert.assertEquals(existing.body(), 401, existing.statusCode());
        Assert.assertEquals(missing.body(), 401, missing.statusCode());

        Assert.assertEquals(List.of("admin"), syncUsers(savedLogins("admin", "eadNobody")));
    }

    // as the web client reads it after the login, by a navigator of its own
    private static String navigatorAgentToken(AuthenticationToken token) throws Exception {
        RemoteNavigatorInterface navigator = TestServer.navigator(rmiPort, token);
        try {
            return LogicsSessionObject.getClientSettings(ExternalRequest.EMPTY, navigator, null).webAgentToken;
        } finally {
            navigator.close();
        }
    }

    // a navigator runs an action by its name only through its controller, which lets it in as the API does : the clients'
    // own calls, of the API, run for a logged-in user who may not run code - there and over HTTP -, another action is
    // refused, and a name executeNavigatorAction is given as no notification is taken for an element's
    @Test
    public void aNavigatorRunsAnActionByItsNameOnlyThroughItsController() throws Exception {
        String token = noauth("HttpRoleSettings.hrsUser&p=eadNavigatorUser", "");
        RemoteNavigatorInterface navigator = TestServer.navigator(rmiPort, new AuthenticationToken(token));
        try {
            Assert.assertNull(exec(navigator, 0, "SystemEvents.onClientStartedApply[]"));
            Assert.assertNull(exec(navigator, 1, "SystemEvents.toggleLogsPinMode[]"));
            for (String clientCall : new String[]{"SystemEvents.onClientStartedApply[]", "SystemEvents.toggleLogsPinMode[]"})
                call(clientCall, "", "Authorization", "Bearer " + token);

            int runs = runs();
            Assert.assertTrue(exec(navigator, 2, "HttpNavigatorAction.hnaRun[]").contains("enableAPI"));
            String notFound = refusal(navigator, 3, "HttpNavigatorAction.hnaNoElement", 1);
            Assert.assertEquals(notFound, refusal(navigator, 4, "HttpNavigatorAction.hnaRun[]", 0));
            Assert.assertEquals(notFound, refusal(navigator, 5, "HttpNavigatorAction.hnaApiRun[]", 0));
            Assert.assertEquals(runs, runs());
        } finally {
            navigator.close();
        }
    }

    private static final String API_CHANGE = "HttpNavigatorAction.hnaApiRun[]", API_READ = "HttpRoleSettings.hrsApiRead[]",
            API_PROPERTY = "HttpRoleSettings.hrsApiProperty[]", API_LOCAL = "HttpRoleSettings.hrsApiLocal[]";

    // @@api opens an action to a logged-in user, and the user's role may forbid it : over HTTP and by the controller of a
    // navigator and of a form, an action and a property. An action that changes nothing and a local property are no change to
    // a role, as on a form. A form shown READONLY forbids the changes itself, to all but whom a role permits them - the
    // interpreter's run, which is a change, among them
    @Test
    public void aRoleForbidsAnActionOfTheApi() throws Exception {
        List<String> all = List.of(API_CHANGE, API_READ, API_PROPERTY, API_LOCAL), nothing = List.of();
        List<String> changes = List.of(API_CHANGE, API_PROPERTY), noChanges = List.of(API_READ, API_LOCAL);
        assertRole("noview", all, noChanges, true);
        assertRole("readonly", noChanges, noChanges, true);
        assertRole("forbidden", nothing, nothing, false);
        assertRole("permitted", changes, changes, false);
        assertRole("hidden", nothing, nothing, true);
        assertRole("interpreter", all, nothing, true);
    }

    // a script a controller sends is logged before its access is checked, as one sent to /eval, and is not compiled when refused
    @Test
    public void aRefusedScriptOfAControllerIsLogged() throws Exception {
        String marker = "eadLogged" + UUID.randomUUID().toString().replace("-", "");
        RemoteNavigatorInterface navigator = TestServer.navigator(rmiPort, new AuthenticationToken(noauth("HttpRoleSettings.hrsUser&p=eadScriptUser", "")));
        try {
            String refusal = controllerError(navigator.eval(0, -1, "run() { " + marker + "(); }", false, new Object[0], null));
            Assert.assertTrue(refusal, refusal != null && refusal.contains("enableAPI"));
        } finally {
            navigator.close();
        }
        String entry = ExternalApiAccessIT.evalLogEntry(marker, 0);
        Assert.assertTrue(entry, entry.startsWith("EVAL - User : eadScriptUser"));
    }

    // opened : what the kind of a role lets in, readonly - by the controller of a form shown READONLY, syncUsers - whether
    // it lets in the desktop client's call of this name. The clients' other calls run whatever the role forbids
    private static void assertRole(String kind, List<String> opened, List<String> readonly, boolean syncUsers) throws Exception {
        String token = noauth("HttpRoleSettings.hrsInterpreterUser&p=eadApi" + kind + "&p=" + kind, "");
        String login = "Bearer " + token;
        int runs = runs();

        for (String action : new String[]{API_CHANGE, API_READ})
            assertLetIn(kind, opened.contains(action), post(action, "", "Authorization", login));
        RemoteNavigatorInterface navigator = TestServer.navigator(rmiPort, new AuthenticationToken(token));
        try {
            Assert.assertNull(kind, exec(navigator, 0, "SystemEvents.onClientStartedApply[]"));
            Assert.assertNull(kind, exec(navigator, 1, "SystemEvents.toggleLogsPinMode[]"));
            assertController(kind, opened, show(navigator, 2, "HttpRoleSettings.hrsShow[]"), 0);
            assertController(kind + ", READONLY", readonly, show(navigator, 3, "HttpRoleSettings.hrsShowReadonly[]"), 0);
            assertController(kind, opened, navigator, 4);
        } finally {
            navigator.close();
        }
        Assert.assertEquals(kind, runs + (opened.contains(API_CHANGE) ? 3 : 0) + (readonly.contains(API_CHANGE) ? 1 : 0), runs());

        for (String clientCall : new String[]{"Authentication.getAuthToken", "Authentication.getCurrentUserLocale"})
            call(clientCall, "", "Authorization", login);
        assertLetIn(kind, syncUsers, post("Authentication.syncUsers&p=eadComputer", savedLogins("admin"), "Authorization", login));
    }

    private static void assertLetIn(String kind, boolean letIn, HttpResponse<String> response) {
        Assert.assertEquals(kind + " " + response.body(), letIn ? 200 : 403, response.statusCode());
        assertLetIn(kind, letIn, letIn ? null : response.body());
    }

    // what a controller, whose requests are numbered from the given one, lets in. The property with @@nopolicy too is changed
    // whatever the role, and the form, forbids
    private static void assertController(String kind, List<String> opened, RemoteRequestInterface controller, long requestIndex) throws Exception {
        for (String action : new String[]{API_CHANGE, API_READ})
            assertLetIn(kind + " " + action, opened.contains(action), exec(controller, requestIndex++, action));
        for (String property : new String[]{API_PROPERTY, API_LOCAL})
            assertLetIn(kind + " " + property, opened.contains(property), change(controller, requestIndex++, property));
        Assert.assertNull(kind, change(controller, requestIndex, "HttpRoleSettings.hrsApiNoPolicyProperty[]"));
    }

    // what a form lists in its CUSTOMS is opened by its controller alone, by the name it has there and by its own one, as what
    // it is, an action or a property; what the form does not list is refused as everywhere
    @Test
    public void aFormsControllerRunsWhatTheFormOpens() throws Exception {
        String token = noauth("HttpRoleSettings.hrsUser&p=eadFormUser", "");
        RemoteNavigatorInterface navigator = TestServer.navigator(rmiPort, new AuthenticationToken(token));
        try {
            RemoteFormInterface form = show(navigator, 0, "HttpRoleSettings.hrsShow[]");
            for (RemoteRequestInterface controller : new RemoteRequestInterface[]{form, navigator}) {
                boolean opened = controller == form;
                long requestIndex = opened ? 0 : 1;
                for (String action : new String[]{"hrsFormPing", "HttpRoleSettings.hrsPing[]"})
                    assertOpened(action, opened, exec(controller, requestIndex++, action));
                for (String property : new String[]{"hrsFormChange", "HttpRoleSettings.hrsFormProperty[]"})
                    assertOpened(property, opened, change(controller, requestIndex++, property));
            }
            Assert.assertTrue(change(form, 4, "hrsFormPing").contains("use exec"));
            Assert.assertTrue(exec(form, 5, "hrsFormChange").contains("use change"));
            Assert.assertTrue(exec(form, 6, "HttpRoleSettings.hrsNoPolicy[]").contains("enableAPI"));
        } finally {
            navigator.close();
        }
    }

    // a name of the form's own is not found elsewhere, that of the logics is refused
    private static void assertOpened(String name, boolean opened, String error) {
        Assert.assertTrue(name + " " + error, opened ? error == null : error != null && error.contains(name.contains(".") ? "enableAPI" : "was not found"));
    }

    private static void assertLetIn(String kind, boolean letIn, String error) {
        Assert.assertTrue(kind + " " + error, letIn ? error == null : error != null && error.contains("Api is disabled") && error.contains("unless the user's roles forbid"));
    }

    // a call of the API that answers with a notification's id is run by the client given the id, one opened after the call
    // included, and the id does not tell the next one
    @Test
    public void aCallGivenAnIdIsRunByTheClientGivenIt() throws Exception {
        String token = noauth("HttpRoleSettings.hrsUser&p=eadHanded", "");
        int runs = runs();
        int first = handOut(token), second = handOut(token);
        Assert.assertNotEquals(first + 1, second);
        Assert.assertTrue(first > 0 && second > 0);
        RemoteNavigatorInterface client = TestServer.navigator(rmiPort, new AuthenticationToken(token));
        try {
            client.executeNavigatorAction(0, -1, String.valueOf(second), 2, null);
            Assert.assertEquals(runs + 1, runs());
        } finally {
            client.close();
        }
    }

    private static int handOut(String token) throws Exception {
        return Integer.parseInt(call("HttpNavigatorAction.hnaApiRun", "", "Authorization", "Bearer " + token, "Need-Notification-Id", "TRUE"));
    }

    // a thread of NEWEXECUTOR ... CLIENT ... WAIT starts one of its own : the operator, waiting for the first one by then,
    // failed with a ConcurrentModificationException. The test runs the threads as the client does, as its server sends them
    @Test
    public void aThreadOfTheClientStartsAnotherOne() throws Exception {
        String token = noauth("HttpRoleSettings.hrsUser&p=eadClientThreads", "");
        RemoteNavigatorInterface navigator = TestServer.navigator(rmiPort, new AuthenticationToken(token));
        try {
            FutureTask<String> operator = new FutureTask<>(() -> exec(navigator, 0, "HttpClientThreads.hctNested[]"));
            new Thread(operator).start();
            ClientCallBackInterface callBack = navigator.getClientCallBack();
            for (long requestIndex = 1; !operator.isDone(); Thread.sleep(50)) {
                List<LifecycleMessage> messages = callBack.pullMessages();
                if (messages != null)
                    for (LifecycleMessage message : messages)
                        if (message instanceof PushMessage)
                            navigator.executeNavigatorAction(requestIndex++, -1, String.valueOf(((PushMessage) message).idNotification), 2, null);
            }
            Assert.assertNull(operator.get());
        } finally {
            navigator.close();
        }
    }

    // a notification registered in NEWEXECUTOR ... THREADS starts a thread : a client runs it once the operator is over, and
    // the thread was refused by the operator's closed pool
    @Test
    public void aNotificationOfAnEndedPoolStartsAThread() throws Exception {
        String notification = noauth("HttpClientThreads.hctNotification[]", "");
        RemoteNavigatorInterface navigator = TestServer.navigator(rmiPort, new AuthenticationToken(noauth("HttpRoleSettings.hrsUser&p=eadNotificationThread", "")));
        try {
            navigator.executeNavigatorAction(0, -1, notification, 2, null);
        } finally {
            navigator.close();
        }
    }

    // The client sends back only the last action's result. If the navigator's first request asks a question, the
    // question must stay last and the error in the customization must be reported once, after the answer.
    @Test
    public void aBrokenCustomizationLeavesTheQuestionLast() throws Exception {
        String token = noauth("HttpRoleSettings.hrsInterpreterUser&p=eadCustomize", "");
        String code = "NAVIGATOR { eadNoSuchElement 'Renamed'; }";
        int runs = runs();
        call("HttpExtendCode.hecSetBroken&p=" + URLEncoder.encode(code, StandardCharsets.UTF_8), "", "Authorization", "Bearer " + token);
        try {
            RemoteNavigatorInterface navigator = TestServer.navigator(rmiPort, new AuthenticationToken(token));
            try {
                ServerResponse question = navigator.eval(0, -1, "ASK 'Run?' DO HttpNavigatorAction.hnaRun();", true, new Object[0], null);
                Assert.assertTrue(question.resumeInvocation);
                Assert.assertEquals(ConfirmClientAction.class, question.actions[question.actions.length - 1].getClass());
                Assert.assertEquals(0, customizationErrors(question));

                ServerResponse answer = navigator.continueServerInvocation(question.requestIndex, -1, 0, JOptionPane.YES_OPTION);
                Assert.assertFalse(answer.resumeInvocation);
                Assert.assertEquals(runs + 1, runs());
                Assert.assertEquals(1, customizationErrors(answer));
                Assert.assertEquals(0, customizationErrors(navigator.voidNavigatorAction(1, -1, -1)));
            } finally {
                navigator.close();
            }
        } finally {
            call("HttpExtendCode.hecReset", "", "Authorization", "Bearer " + token);
        }
    }

    private static long customizationErrors(ServerResponse response) {
        return Arrays.stream(response.actions).filter(action -> action instanceof MessageClientAction &&
                ((MessageClientAction) action).textMessage.contains("eadNoSuchElement")).count();
    }

    // a call without a login is asked for one whatever it calls, also if the roles of the anonymous user do not let it run code
    // in the interpreter, which opens the API to a user : it is not told that the API is closed
    @Test
    public void aCallWithoutALoginIsAskedForOneFirst() throws Exception {
        noauth("HttpRoleSettings.hrsInterpreterUser&p=eadAnonymous&p=noview", "");
        try {
            noauth("HttpRoleSettings.hrsAnonymousRole&p=eadAnonymous&p=1", "");
            for (String action : new String[]{"HttpRoleSettings.hrsPing", "Authentication.getCurrentUserLocale"}) {
                HttpResponse<String> response = post(action, "");
                Assert.assertEquals(action + " " + response.body(), 401, response.statusCode());
            }
        } finally {
            noauth("HttpRoleSettings.hrsAnonymousRole&p=eadAnonymous", "");
        }
    }

    // the UI's guest - a client with no login, once the UI is open to anonymous access - starts as a logged-in user does : its
    // navigator runs the clients' own calls, of the API, and refuses another action, while a call with no login over HTTP
    // is still refused them
    @Test
    public void theUIGuestRunsTheClientsOwnCalls() throws Exception {
        noauth("HttpClientSettings.hcsEnableUI&p=2", "");
        try {
            RemoteNavigatorInterface navigator = TestServer.navigator(rmiPort, AuthenticationToken.ANONYMOUS);
            try {
                Assert.assertNull(exec(navigator, 0, "SystemEvents.onClientStartedApply[]"));
                Assert.assertNull(exec(navigator, 1, "SystemEvents.toggleLogsPinMode[]"));
                Assert.assertNull(exec(navigator, 2, "SystemEvents.toggleLogsPinMode[]"));

                int runs = runs();
                Assert.assertNotNull(exec(navigator, 3, "HttpNavigatorAction.hnaRun[]"));
                Assert.assertEquals(runs, runs());
            } finally {
                navigator.close();
            }
            HttpResponse<String> anonymous = post("SystemEvents.onClientStartedApply[]", "");
            Assert.assertEquals(anonymous.body(), 401, anonymous.statusCode());

            for (String kind : new String[]{"noview", "forbidden"})
                noauth("HttpRoleSettings.hrsInterpreterUser&p=eadGuest" + kind + "&p=" + kind, "");
            assertGuest("noview", true);
            assertGuest("forbidden", false);
            noauth("HttpRoleSettings.hrsServer&p=1", "");
            try { // and once the API is open to a logged-in user
                assertGuest("forbidden", false);
            } finally {
                noauth("HttpRoleSettings.hrsServer", "");
            }
        } finally {
            noauth("HttpClientSettings.hcsEnableUI", "");
        }
    }

    // the guest with a role of the kind : an action of the API runs as the role lets it, else it is refused as another action
    // is, the client's own call runs always, and over HTTP a login is asked for whatever the role forbids
    private static void assertGuest(String kind, boolean letIn) throws Exception {
        String role = "HttpRoleSettings.hrsAnonymousRole&p=eadGuest" + kind;
        int runs = runs();
        noauth(role + "&p=1", "");
        try {
            RemoteNavigatorInterface navigator = TestServer.navigator(rmiPort, AuthenticationToken.ANONYMOUS);
            try {
                Assert.assertNull(kind, exec(navigator, 0, "SystemEvents.onClientStartedApply[]"));
                String refusal = exec(navigator, 1, "HttpNavigatorAction.hnaRun[]");
                Assert.assertNotNull(kind, refusal);
                Assert.assertEquals(kind, letIn ? null : refusal, exec(navigator, 2, API_CHANGE));
            } finally {
                navigator.close();
            }
            HttpResponse<String> anonymous = post(API_CHANGE, "");
            Assert.assertEquals(anonymous.body(), 401, anonymous.statusCode());
            Assert.assertEquals(kind, runs + (letIn ? 1 : 0), runs());
        } finally {
            noauth(role, "");
        }
    }

    // the notification a call of the API answers with the id of is run by a client of the call's user alone, the one the action
    // makes itself by any client that is given its id
    @Test
    public void theNotificationOfACallIsRunByItsCallerAlone() throws Exception {
        String caller = noauth("HttpRoleSettings.hrsUser&p=eadCaller", "");
        RemoteNavigatorInterface client = TestServer.navigator(rmiPort, new AuthenticationToken(caller)),
                other = TestServer.navigator(rmiPort, new AuthenticationToken(noauth("HttpRoleSettings.hrsUser&p=eadNotCaller", "")));
        try {
            String id = String.valueOf(handOut(caller));
            assertRun(false, other, 0, id);
            assertRun(true, client, 0, id);
            assertRun(true, other, 1, noauth("HttpNavigatorAction.hnaNotification", ""));
        } finally {
            client.close();
            other.close();
        }
    }

    // whether the client, given the id of a notification that runs an action of HttpNavigatorAction, runs it
    private static void assertRun(boolean run, RemoteNavigatorInterface client, long requestIndex, String id) throws Exception {
        int runs = runs();
        client.executeNavigatorAction(requestIndex, -1, id, 2, null);
        Assert.assertEquals(runs + (run ? 1 : 0), runs());
    }

    // how many times the actions of HttpNavigatorAction have run
    private static int runs() throws Exception {
        return Integer.parseInt(noauth("HttpNavigatorAction.hnaReadRuns", ""));
    }

    // a call of an action by its name through a controller, a navigator's as the clients make their own : the message it is
    // refused with, null if the action ran
    private static String exec(RemoteRequestInterface controller, long requestIndex, String name) throws Exception {
        return controllerError(controller.exec(requestIndex, -1, name, new Object[0], null));
    }

    // the same for a change of a property
    private static String change(RemoteRequestInterface controller, long requestIndex, String name) throws Exception {
        return controllerError(controller.change(requestIndex, -1, name, new Object[0], "1"));
    }

    // the form an action run through a navigator's controller shows
    private static RemoteFormInterface show(RemoteNavigatorInterface navigator, long requestIndex, String name) throws Exception {
        ServerResponse response = navigator.exec(requestIndex, -1, name, new Object[0], null);
        Assert.assertNull(controllerError(response));
        for (ClientAction action : response.actions)
            if (action instanceof FormClientAction)
                return ((FormClientAction) action).remoteForm;
        throw new AssertionError(name + " shows no form");
    }

    // the message a controller's call is refused with, null for one that is run
    private static String controllerError(ServerResponse response) {
        ControllerCallbackClientAction answer = null;
        for (ClientAction action : response.actions)
            if (action instanceof ControllerCallbackClientAction) {
                Assert.assertNull(answer);
                answer = (ControllerCallbackClientAction) action;
            }
        if (answer instanceof ControllerExceptionClientAction)
            return ((ControllerExceptionClientAction) answer).message;
        Assert.assertTrue(answer instanceof ControllerResultClientAction);
        return null;
    }

    // the message a navigator refuses a call of an element, or of a notification, with
    private static String refusal(RemoteNavigatorInterface navigator, long requestIndex, String name, int type) {
        return Assert.assertThrows(RemoteInternalException.class, () -> navigator.executeNavigatorAction(requestIndex, -1, name, type, null)).getMessage();
    }

    // an address the platform signs, of an action or of a script, is let in with no login for the values it gives as p, and
    // runs with them alone : what is put after the signature is ignored, and nothing can be put before it
    @Test
    public void aSignedAddressIsLetInForItsValues() throws Exception {
        for (String link : new String[]{"hslLinkRun", "hslLinkScript", "hslLinkScriptAction"}) {
            String address = noauth("HttpSignedLink." + link + "&p=1&p=2", "");
            assertAnswer("1;2", address);
            assertClosed(address.replace("p=2", "p=3"));
            assertAnswer("1;2", address + "&second=3");
            assertAnswer("1;2", address + "&p=3");
            assertClosed(address.replace("&signature=", "&second=3&signature="));
            assertClosed(address.replace("&signature=", "&p=3&signature="));
        }
    }

    // a value is let in as it was given, whatever is encoded in it, and a body adds nothing to the values
    @Test
    public void aSignedAddressKeepsItsValuesAsGiven() throws Exception {
        String address = noauth("HttpSignedLink.hslLinkRun&p=%D0%B0+%26signature%3D1&p=%2B%25", "");
        assertAnswer("а &signature=1;+%", address);
        HttpResponse<String> response = TestServer.post(httpPort, address, "body", "text/plain");
        Assert.assertEquals(response.body(), 200, response.statusCode());
        Assert.assertEquals("а &signature=1;+%", response.body());
    }

    // a client or a proxy may encode the values in another way : the address is still let in, for the same values
    @Test
    public void aSignedAddressIsLetInEncodedInAnotherWay() throws Exception {
        String address = noauth("HttpSignedLink.hslLinkRun&p=a+%7E*&p=%241%2C%2F", "");
        assertAnswer("a ~*;$1,/", address);
        String[][] encodings = {{"+", "%20"}, {"%7E", "~"}, {"*", "%2A"}, {"%24", "$"}, {"%2C", ","}, {"%2F", "%2f"}};
        for (String[] encoding : encodings) {
            Assert.assertTrue(address, address.contains(encoding[0]));
            address = address.replace(encoding[0], encoding[1]);
            assertAnswer("a ~*;$1,/", address);
        }
        assertClosed(address.replace("$1", "$2"));
        assertClosed(address.replace("$1,", "$1%252C"));
    }

    // a client of the server itself names the action or the script, and gives the parameters, apart from the address : the
    // signature lets in those of the address only
    @Test
    public void aSignedAddressIsLetInForItsActionOnly() throws Exception {
        String exec = noauth("HttpSignedLink.hslLinkRun&p=1&p=2", "");
        ExternalRequest.Param[] other = {ExternalRequest.getSystemParam("3"), ExternalRequest.getSystemParam("4")};
        Assert.assertEquals("1;2", exec("HttpSignedLink.hslRun", exec, other));
        Assert.assertThrows(AuthenticationException.class, () -> exec("HttpSignedLink.hslOther", exec, other));

        String eval = noauth("HttpSignedLink.hslLinkScriptAction&p=1&p=2", "");
        String signed = eval.substring(eval.indexOf("script=") + "script=".length(), eval.indexOf("&p="));
        Assert.assertEquals("1;2", eval(URLDecoder.decode(signed, StandardCharsets.UTF_8), eval, other));
        String script = "RETURN 'other';";
        Assert.assertThrows(AuthenticationException.class, () -> eval(script, eval, other));
        Assert.assertThrows(AuthenticationException.class, () -> eval(script, exec, other));
    }

    private static Object exec(String action, String address, ExternalRequest.Param[] params) throws Exception {
        return result(logics().exec(AuthenticationToken.ANONYMOUS, TestServer.connection(), action, request(address, params)));
    }

    private static Object eval(String script, String address, ExternalRequest.Param[] params) throws Exception {
        return result(logics().eval(AuthenticationToken.ANONYMOUS, TestServer.connection(), true, ExternalRequest.getSystemParam(script), request(address, params)));
    }

    private static Object result(ExternalResponse response) {
        return ((ResultExternalResponse) response).results[0].value;
    }

    // a request of the address given, with the parameters given in place of its own
    private static ExternalRequest request(String address, ExternalRequest.Param[] params) {
        String path = address.substring(0, address.indexOf('?')), query = address.substring(path.length() + 1);
        String signature = query.substring(query.indexOf("&signature=") + "&signature=".length());
        String[] none = new String[0];
        return new ExternalRequest(params, none, none, none, none, null, null, null, "http", "GET", "localhost", httpPort, "", path, "", query,
                null, null, new byte[0], signature, null, false, false);
    }

    // where one value ends and the next one begins is signed too
    @Test
    public void aSignedAddressKeepsItsValuesApart() throws Exception {
        String address = noauth("HttpSignedLink.hslLinkRun&p=1%2C2&p=3", "");
        assertAnswer("1,2;3", address);
        assertClosed(address.replace("p=1%2C2&p=3", "p=1&p=2%2C3"));
    }

    private static void assertAnswer(String answer, String address) throws Exception {
        HttpResponse<String> response = TestServer.get(httpPort, address);
        Assert.assertEquals(response.body(), 200, response.statusCode());
        Assert.assertEquals(answer, response.body());
    }

    private static void assertClosed(String address) throws Exception {
        HttpResponse<String> response = TestServer.get(httpPort, address);
        Assert.assertEquals(response.body(), 401, response.statusCode());
    }

    private static RemoteLogicsInterface logics() throws Exception {
        return RMIUtils.<RemoteLogicsLoaderInterface>rmiLookup("localhost", rmiPort, "default", "RemoteLogicsLoader").getLogics();
    }

    // as the web client names a provider's user, and with the web client's secret
    private static OAuth2Authentication oauthLogin(String userName, String email) {
        return oauthLogin(userName, email, null);
    }

    private static OAuth2Authentication oauthLogin(String userName, String email, Boolean emailVerified) {
        Map<String, Object> userInfo = new HashMap<>();
        userInfo.put("email", email);
        if (emailVerified != null)
            userInfo.put("email_verified", emailVerified);
        userInfo.put("name", "First Last");
        return new OAuth2Authentication(userName, "eadProvider", "secretKey", userInfo);
    }

    // the first login of a provider's user refused, with no user created
    private static void assertRefused(RemoteLogicsInterface logics, OAuth2Authentication login) throws Exception {
        try {
            logics.authenticateUser(login);
            Assert.fail("the first OAuth login of " + login.getUserName() + " logged in while registration is disabled");
        } catch (LoginException e) {
            // refused
        }
        Assert.assertFalse(userExists(login.getUserName()));
    }

    // by the desktop client's call, which keeps of the logins it is given those of the users that can log in
    private static boolean userExists(String login) throws Exception {
        return !syncUsers(savedLogins(login)).isEmpty();
    }

    // the logins as the desktop client sends them
    private static String savedLogins(String... logins) {
        return new JSONArray(logins).toString();
    }

    private static String syncToken;
    // the desktop client's call after the login, by the token of a user of its own
    private static List<Object> syncUsers(String savedLogins) throws Exception {
        if (syncToken == null)
            syncToken = noauth("HttpRoleSettings.hrsUser&p=eadSyncUser", "");
        return new JSONArray(call("Authentication.syncUsers&p=eadComputer", savedLogins, "Authorization", "Bearer " + syncToken)).toList();
    }

    // an anonymous call that has to run : its answer
    private static String noauth(String action, String body) throws Exception {
        return call(action, body);
    }

    // an anonymous call the API lets in (it refuses with 401), which the action itself refuses
    private static void refusedByAction(String action, String body) throws Exception {
        HttpResponse<String> response = post(action, body);
        Assert.assertEquals(action + ": " + response.body(), 403, response.statusCode());
    }

    private static String call(String action, String body, String... headers) throws Exception {
        HttpResponse<String> response = post(action, body, headers);
        Assert.assertEquals(action + ": " + response.body(), 200, response.statusCode());
        return response.body();
    }

    // the action with its parameters after it, its signature's brackets escaped : a body that is a json array or object
    // is sent as json
    private static HttpResponse<String> post(String action, String body, String... headers) throws Exception {
        String contentType = body.startsWith("[") || body.startsWith("{") ? "application/json" : "text/plain";
        return TestServer.post(httpPort, "/exec?action=" + action.replace("[", "%5B").replace("]", "%5D"), body, contentType, headers);
    }
}

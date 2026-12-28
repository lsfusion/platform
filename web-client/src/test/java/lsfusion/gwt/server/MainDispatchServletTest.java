package lsfusion.gwt.server;

import lsfusion.gwt.client.base.exception.RemoteInternalDispatchException;
import lsfusion.gwt.server.navigator.handlers.LogClientExceptionActionHandler;
import lsfusion.http.authentication.LSFAuthenticationToken;
import lsfusion.http.provider.logics.LogicsProvider;
import lsfusion.interop.base.exception.RemoteInternalException;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.logics.ServerSettings;
import org.junit.After;
import org.junit.Test;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Locale;

import static lsfusion.http.Fakes.fake;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

// what of an internal error the browser gets: the message always, the stacks - only a user with a login, and in the
// development mode
public class MainDispatchServletTest {

    @After
    public void logout() {
        SecurityContextHolder.clearContext();
    }

    @Test
    public void stacksGivenToALogin() {
        assertStacks(true, new AuthenticationToken("token"), false);
    }

    @Test
    public void stacksNotGivenWithoutALogin() {
        assertStacks(false, AuthenticationToken.ANONYMOUS, false);
    }

    @Test
    public void stacksGivenInDevMode() {
        assertStacks(true, AuthenticationToken.ANONYMOUS, true);
    }

    private static void assertStacks(boolean given, AuthenticationToken token, boolean inDevMode) {
        SecurityContextHolder.getContext().setAuthentication(new LSFAuthenticationToken("", "", token, Locale.getDefault()));
        ServerSettings settings = new ServerSettings(null, null, null, null, null, null, null, inDevMode, 0, false, null, false, null, null, null, false);
        LogicsProvider logicsProvider = fake(LogicsProvider.class, (method, args) -> method.equals("getServerSettings") ? settings : null);

        RemoteInternalDispatchException exception = (RemoteInternalDispatchException) new MainDispatchServlet(logicsProvider, null, null, null)
                .fromWebServerToWebClient(new RemoteInternalException("message", "lsf stack", "async stacks"));

        assertTrue(exception.getMessage(), exception.getMessage().contains("message"));
        if (given) {
            assertNotNull(exception.javaStack);
            assertEquals("lsf stack", exception.lsfStack);
            assertEquals("async stacks", exception.asyncStacks);
        } else {
            assertNull(exception.javaStack);
            assertNull(exception.lsfStack);
            assertNull(exception.asyncStacks);
            // the client reports the exception back: no stack of the report itself is taken for the error's
            assertEquals("", RemoteInternalException.getJavaStack(LogClientExceptionActionHandler.fromWebServerToAppServer(exception)));
        }
    }
}

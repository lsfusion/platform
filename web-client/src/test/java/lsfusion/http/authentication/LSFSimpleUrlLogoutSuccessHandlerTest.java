package lsfusion.http.authentication;

import lsfusion.http.controller.ExternalRequestHandler;
import lsfusion.interop.base.exception.AuthenticationException;
import org.junit.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;

import javax.servlet.http.HttpSession;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.springframework.security.web.WebAttributes.AUTHENTICATION_EXCEPTION;

// The logout ends the session and passes to the login page what the session has for it to show, an exception or a text
public class LSFSimpleUrlLogoutSuccessHandlerTest {

    // the login page was not opened after the refusal
    @Test
    public void logoutAfterRefusedCall() throws Exception {
        MockHttpSession session = new MockHttpSession();
        AuthenticationException refusal = new AuthenticationException("refused", true);
        ExternalRequestHandler.processFailedAuthentication(request("/exec", session), new MockHttpServletResponse(), refusal, null);
        assertEquals(refusal, shownAfterLogout(session));
    }

    @Test
    public void logoutWithTextToShow() throws Exception {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute(AUTHENTICATION_EXCEPTION, "text");
        assertEquals("text", shownAfterLogout(session));
    }

    @Test
    public void logoutWithNothingToShow() throws Exception {
        assertNull(shownAfterLogout(new MockHttpSession()));
    }

    // what the login page shows after the logout
    private static Object shownAfterLogout(MockHttpSession session) throws Exception {
        MockHttpServletRequest request = request("/logout", session);
        MockHttpServletResponse response = new MockHttpServletResponse();
        new LSFSimpleUrlLogoutSuccessHandler().onLogoutSuccess(request, response, null);
        assertTrue(session.isInvalid());
        assertEquals("/login", response.getRedirectedUrl());
        HttpSession next = request.getSession(false); // started only to pass something on
        return next != null ? next.getAttribute(AUTHENTICATION_EXCEPTION) : null;
    }

    private static MockHttpServletRequest request(String path, MockHttpSession session) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setServletPath(path);
        request.setSession(session);
        return request;
    }
}

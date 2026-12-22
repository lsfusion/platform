package lsfusion.http.authentication;

import com.google.common.base.Throwables;
import lsfusion.base.Pair;
import lsfusion.base.ServerUtils;
import lsfusion.gwt.client.base.exception.AppServerNotAvailableDispatchException;
import lsfusion.http.controller.MainController;
import lsfusion.http.provider.logics.LogicsProvider;
import lsfusion.interop.base.exception.LockedException;
import lsfusion.interop.base.exception.RemoteMessageException;
import lsfusion.interop.connection.AuthenticationToken;
import lsfusion.interop.connection.authentication.OAuth2Authentication;
import lsfusion.interop.logics.LogicsSessionObject;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;

import javax.servlet.ServletContext;
import javax.servlet.ServletException;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static lsfusion.base.BaseUtils.nvl;

public class LSFAuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private static final String AUTH_SECRET_KEY = "authSecret";

    private final LogicsProvider logicsProvider;
    private final ServletContext servletContext;

    public LSFAuthenticationSuccessHandler(LogicsProvider logicsProvider, ServletContext servletContext) {
        this.logicsProvider = logicsProvider;
        this.servletContext = servletContext;
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException, ServletException {
        authentication = convertToken(request, response, authentication);
        if (authentication == null) {
            return;
        }
        // setting cookie before super.onAuthenticationSuccess() to have right cookie-path
        Cookie localeCookie = new Cookie(ServerUtils.LOCALE_COOKIE_NAME, "");
        Locale userLocale = LSFAuthenticationToken.getUserLocale(authentication);
        if (userLocale != null) {
            localeCookie.setValue(userLocale.toString());
            localeCookie.setMaxAge(60 * 60 * 24 * 365 * 5);
        } else {
            // removes cookie
            localeCookie.setMaxAge(0);
        }
        response.addCookie(localeCookie);

        // Prefer the `returnTo` request param (set by OAuthAuthorizeHandler and carried through
        // the login form into /login_check) over the session-backed saved request: the param
        // survives a login session rotation that can drop the session attribute on some servlet
        // containers, which would otherwise bounce the user to the app instead of OAuth consent.
        // Restricted to a local /oauth/authorize path to avoid an open redirect.
        String returnTo = nvl(LSFOAuth2AuthorizationRequestRepository.getStartRequest(request), request).getParameter("returnTo"); // a login through a provider has it in the request it started with
        if (isValidOAuthReturnTo(returnTo)) {
            getRedirectStrategy().sendRedirect(request, response, returnTo);
            return;
        }

        String savedRequest = LSFLoginUrlAuthenticationEntryPoint.requestCache.getRequest(request);
        if (savedRequest != null) {
            getRedirectStrategy().sendRedirect(request, response, savedRequest);
        } else {
            super.onAuthenticationSuccess(request, response, authentication);
        }
    }

    // Only a local path to the OAuth authorize endpoint may be used as a post-login redirect
    // target — prevents /login?returnTo=//evil.example (or a scheme-bearing URL) from turning
    // login success into an open redirect. The 2FA success path (TwoFactorAuthenticationFilter)
    // goes through this handler too.
    private static boolean isValidOAuthReturnTo(String returnTo) {
        if (returnTo == null || returnTo.isEmpty())
            return false;
        if (!returnTo.startsWith("/") || returnTo.startsWith("//"))
            return false;
        for (int i = 0; i < returnTo.length(); i++) {
            char c = returnTo.charAt(i);
            if (c < 0x20 || c == 0x7f) // reject control chars (response-splitting guard)
                return false;
        }
        int q = returnTo.indexOf('?');
        String path = q >= 0 ? returnTo.substring(0, q) : returnTo;
        return path.equals("/oauth/authorize");
    }

    // with no saved request an OAuth login opens the application server it started on
    @Override
    protected String determineTargetUrl(HttpServletRequest request, HttpServletResponse response) {
        HttpServletRequest startRequest = LSFOAuth2AuthorizationRequestRepository.getStartRequest(request);
        return startRequest != null ? MainController.getURLPreservingParameters("/main", null, startRequest) : super.determineTargetUrl(request, response);
    }

    // the login of an OAuth provider to the login of the application server it started on, null if the server refuses it
    private Authentication convertToken(HttpServletRequest request, HttpServletResponse response, Authentication authentication) throws IOException {
        if (!(authentication instanceof OAuth2AuthenticationToken))
            return authentication;

        // a provider's login is no login of the application: it is dropped from the request's authentication before the
        // application server is asked for a token, which takes its place only if the application server gives one
        SecurityContextHolder.getContext().setAuthentication(null);

        String authorizedClientRegistrationId = ((OAuth2AuthenticationToken) authentication).getAuthorizedClientRegistrationId();
        OAuth2User principal = (OAuth2User) authentication.getPrincipal();
        String username = authorizedClientRegistrationId + ":" + principal.getName();
        LSFAuthenticationToken lsfAuthentication;
        String authSecret = servletContext.getInitParameter(AUTH_SECRET_KEY);
        HttpServletRequest startRequest = LSFOAuth2AuthorizationRequestRepository.getStartRequest(request);
        try {
            Pair<AuthenticationToken, Locale> authLocale = logicsProvider.runRequest(startRequest, (LogicsSessionObject sessionObject, boolean retry) -> {
                try {
                    Map<String, Object> userInfo = new HashMap<>(principal.getAttributes());
                    AuthenticationToken authToken = sessionObject.remoteLogics.authenticateUser(new OAuth2Authentication(username, authorizedClientRegistrationId, authSecret, userInfo));
                    return new Pair<>(authToken, LSFRemoteAuthenticationProvider.getUserLocale(sessionObject, authentication, authToken, request));
                } catch (LockedException le) {
                    throw new org.springframework.security.authentication.LockedException(le.getMessage());
                }
            });

            lsfAuthentication = new LSFAuthenticationToken(username, null, authLocale.first, authLocale.second);
        } catch (org.springframework.security.authentication.LockedException | RemoteMessageException e) {
            request.getSession(true).setAttribute("SPRING_SECURITY_LAST_EXCEPTION", e);
            response.sendRedirect(MainController.getDirectUrl("/login", startRequest));
            lsfAuthentication = null;
        } catch (AppServerNotAvailableDispatchException e) {
            throw Throwables.propagate(e);
        }
        SecurityContextHolder.getContext().setAuthentication(lsfAuthentication);
        return lsfAuthentication;
    }
}
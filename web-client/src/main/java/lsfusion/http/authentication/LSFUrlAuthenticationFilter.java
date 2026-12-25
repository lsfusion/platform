package lsfusion.http.authentication;

import lsfusion.http.controller.ExternalRequestHandler;
import lsfusion.http.controller.MainController;
import org.springframework.lang.NonNull;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Arrays;

public class LSFUrlAuthenticationFilter extends OncePerRequestFilter {
    private final LSFRemoteAuthenticationProvider authenticationProvider;

    public LSFUrlAuthenticationFilter(LSFRemoteAuthenticationProvider authenticationProvider) {
        this.authenticationProvider = authenticationProvider;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        if (request.getServletPath().equals("/login_check") && LSFCrossSiteRequestFilter.isOtherSite(request)) { // the login form is taken from own pages only
            response.sendRedirect(MainController.getDirectUrl("/login", request));
            return;
        }

        String userName = request.getParameter("user");
        String password = request.getParameter("password");

        if (userName != null && password != null) {
            try {
                if (logsIn(request, userName)) // otherwise the address is opened without the login
                    SecurityContextHolder.getContext().setAuthentication(MainController.getAuthentication(request, userName, password, authenticationProvider));
                response.sendRedirect(MainController.getURLPreservingParameters(request.getRequestURI(), Arrays.asList("user", "password"), request));
            } catch (TwoFactorAuthenticationFilter.TwoFactorRequiredException e) { // such a user logs in on the login page: the address is opened without the login
                response.sendRedirect(MainController.getURLPreservingParameters(request.getRequestURI(), Arrays.asList("user", "password"), request));
            } catch (Exception e) {
                ExternalRequestHandler.processFailedAuthentication(request, response, e, Arrays.asList("user", "password"));
            }
            return;
        }
        filterChain.doFilter(request, response);
    }

    // in a browser, by the Sec-Fetch-Site it sends over https and to localhost, an address logs in only the user who opens
    // it - typed, a bookmark, a shortcut -, and not in place of another user logged in; the same user logs in again, as the
    // token of the session may have expired
    private static boolean logsIn(HttpServletRequest request, String userName) {
        String site = request.getHeader("Sec-Fetch-Site");
        return site == null || site.equals("none") && (LSFAuthenticationToken.getAppServerToken().isAnonymous() ||
                userName.equalsIgnoreCase(SecurityContextHolder.getContext().getAuthentication().getName()));
    }
}

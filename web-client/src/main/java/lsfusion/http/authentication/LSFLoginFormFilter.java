package lsfusion.http.authentication;

import lsfusion.http.controller.MainController;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;

import javax.servlet.FilterChain;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

// The login form and the registration one are taken from the web client's own pages (web.xml maps the filter to both): a
// form a page of another site, or of another subdomain or port, posts, as the browser tells by the Sec-Fetch-Site it sends
// over https and to localhost, gets the login page
public class LSFLoginFormFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request, @NonNull HttpServletResponse response,
                                    @NonNull FilterChain chain) throws ServletException, IOException {
        String site = request.getHeader("Sec-Fetch-Site");
        if (request.getMethod().equals("POST") && ("cross-site".equals(site) || "same-site".equals(site)))
            response.sendRedirect(MainController.getDirectUrl("/login", request));
        else
            chain.doFilter(request, response);
    }
}

package lsfusion.http.authentication;

import org.springframework.security.oauth2.client.web.AuthorizationRequestRepository;
import org.springframework.security.oauth2.client.web.HttpSessionOAuth2AuthorizationRequestRepository;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletRequestWrapper;
import javax.servlet.http.HttpServletResponse;
import java.util.HashMap;
import java.util.Map;

// A request names its application server by its parameters (LogicsProviderImpl), and the one a provider redirects back
// with has none of those the login started with: they are kept with the login in the HTTP session
public class LSFOAuth2AuthorizationRequestRepository implements AuthorizationRequestRepository<OAuth2AuthorizationRequest> {

    private static final String START_REQUEST = "LSF_OAUTH2_START_REQUEST";
    private static final String START_QUERY = "LSF_OAUTH2_START_QUERY";
    private static final String START_PARAMETERS = "LSF_OAUTH2_START_PARAMETERS";

    private final HttpSessionOAuth2AuthorizationRequestRepository delegate = new HttpSessionOAuth2AuthorizationRequestRepository();

    public LSFOAuth2AuthorizationRequestRepository() {
        delegate.setAllowMultipleAuthorizationRequests(true); // logins started in several tabs
    }

    // the provider's redirect back with the query and the parameters of the request its login started with, null when the
    // request is no redirect back of a started login
    static HttpServletRequest getStartRequest(HttpServletRequest request) {
        return (HttpServletRequest) request.getAttribute(START_REQUEST);
    }

    @Override
    public OAuth2AuthorizationRequest loadAuthorizationRequest(HttpServletRequest request) {
        return delegate.loadAuthorizationRequest(request);
    }

    @Override
    public void saveAuthorizationRequest(OAuth2AuthorizationRequest authorizationRequest, HttpServletRequest request, HttpServletResponse response) {
        Map<String, Object> attributes = new HashMap<>(authorizationRequest.getAttributes()); // Spring Security 5.3 replaces them
        attributes.put(START_QUERY, request.getQueryString());
        attributes.put(START_PARAMETERS, new HashMap<>(request.getParameterMap()));
        delegate.saveAuthorizationRequest(OAuth2AuthorizationRequest.from(authorizationRequest).attributes(attributes).build(), request, response);
    }

    @Override
    public OAuth2AuthorizationRequest removeAuthorizationRequest(HttpServletRequest request) {
        OAuth2AuthorizationRequest authorizationRequest = delegate.removeAuthorizationRequest(request);
        if (authorizationRequest != null) {
            String query = authorizationRequest.getAttribute(START_QUERY);
            Map<String, String[]> parameters = authorizationRequest.getAttribute(START_PARAMETERS);
            request.setAttribute(START_REQUEST, new HttpServletRequestWrapper(request) {
                @Override
                public String getQueryString() {
                    return query;
                }

                @Override
                public String getParameter(String name) {
                    String[] values = parameters.get(name);
                    return values != null ? values[0] : null;
                }
            });
        }
        return authorizationRequest;
    }
}

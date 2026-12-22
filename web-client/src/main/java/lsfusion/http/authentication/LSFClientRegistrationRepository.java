package lsfusion.http.authentication;

import com.google.common.base.Throwables;
import lsfusion.http.controller.LogicsRequestHandler;
import lsfusion.http.provider.logics.LogicsProvider;
import lsfusion.interop.logics.LogicsConnection;
import lsfusion.interop.logics.LogicsSessionObject;
import org.json.JSONArray;
import org.json.JSONObject;
import org.springframework.lang.NonNull;
import org.springframework.security.oauth2.client.oidc.authentication.OidcIdTokenDecoderFactory;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtDecoderFactory;
import org.springframework.util.Assert;

import javax.servlet.http.HttpServletRequest;
import java.io.IOException;
import java.rmi.RemoteException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class LSFClientRegistrationRepository extends LogicsRequestHandler implements ClientRegistrationRepository, Iterable<ClientRegistration>, JwtDecoderFactory<ClientRegistration> {
    private final Map<LogicsConnection, Map<String, ClientRegistration>> registrations = new ConcurrentHashMap<>();
    private final Map<ClientRegistration, JwtDecoder> jwtDecoders = new ConcurrentHashMap<>();

    public LSFClientRegistrationRepository(LogicsProvider logicsProvider) {
        super(logicsProvider);
    }

    @Override
    public ClientRegistration findByRegistrationId(String registrationId) {
        Assert.hasText(registrationId, "registrationId cannot be empty");
        return getRegistrations().get(registrationId);
    }

    // Spring Security keeps one decoder for a registration id, and application servers may have clients of the same id
    @Override
    public JwtDecoder createDecoder(ClientRegistration clientRegistration) {
        return jwtDecoders.computeIfAbsent(clientRegistration, registration -> new OidcIdTokenDecoderFactory().createDecoder(registration));
    }

    // the clients of the request's application server, on a provider's redirect back of the one the login started on
    private Map<String, ClientRegistration> getRegistrations() {
        HttpServletRequest request = LSFRemoteAuthenticationProvider.getHttpServletRequest();
        HttpServletRequest startRequest = LSFOAuth2AuthorizationRequestRepository.getStartRequest(request);
        try {
            return runRequest(startRequest != null ? startRequest : request, (sessionObject, retry) -> {
                Map<String, ClientRegistration> serverRegistrations = registrations.get(sessionObject.connection);
                if (serverRegistrations == null) {
                    registrations.putIfAbsent(sessionObject.connection, createRegistrationsMap(getOauth2ClientCredentials(sessionObject)));
                    serverRegistrations = registrations.get(sessionObject.connection);
                }
                return serverRegistrations;
            });
        } catch (IOException e) {
            throw Throwables.propagate(e);
        }
    }

    private Map<String, ClientRegistration> createRegistrationsMap(List<ClientRegistration> registrations) {
        ConcurrentHashMap<String, ClientRegistration> result = new ConcurrentHashMap<>();
        for (ClientRegistration registration : registrations) {
            if (result.containsKey(registration.getRegistrationId())) {
                throw new IllegalStateException(String.format("Duplicate key %s",
                        registration.getRegistrationId()));
            }
            result.put(registration.getRegistrationId(), registration);
        }
        return Collections.unmodifiableMap(result);
    }

    private List<ClientRegistration> getOauth2ClientCredentials(LogicsSessionObject sessionObject) throws RemoteException {
        List<ClientRegistration> clientRegistrations = new ArrayList<>();

        String credentials = sessionObject.remoteLogics.getClientCredentials();
        JSONArray jsonArray = credentials != null ? new JSONArray(credentials) : new JSONArray();

        int jsonArrayLength = jsonArray.length();

        for (int i = 0; i < jsonArrayLength; i++) {
            JSONObject jsonobject = jsonArray.getJSONObject(i);
            clientRegistrations.add(ClientRegistration.withRegistrationId(jsonobject.getString("id"))
                    .clientAuthenticationMethod(new ClientAuthenticationMethod(jsonobject.getString("clientAuthenticationMethod")))
                    .scope(jsonobject.getString("scope").split(" "))
                    .authorizationUri(jsonobject.getString("authorizationUri"))
                    .tokenUri(jsonobject.getString("tokenUri"))
                    .jwkSetUri(jsonobject.has("jwkSetUri") ? jsonobject.getString("jwkSetUri") : null)
                    .userInfoUri(jsonobject.getString("userInfoUri"))
                    .userNameAttributeName(jsonobject.getString("userNameAttributeName"))
                    .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                    .clientName(jsonobject.getString("clientName"))
                    .clientId(jsonobject.getString("clientId"))
                    .clientSecret(jsonobject.getString("clientSecret"))
                    .redirectUriTemplate("{baseUrl}/{action}/oauth2/code/{registrationId}").build());
        }
        return clientRegistrations;
    }

    @Override
    @NonNull
    public Iterator<ClientRegistration> iterator() {
        Map<String, ClientRegistration> registrations = getRegistrations();
        if (registrations == null || registrations.size() == 0){
            return Collections.<String, ClientRegistration>emptyMap().values().iterator();
        }
        return registrations.values().iterator();
    }
}

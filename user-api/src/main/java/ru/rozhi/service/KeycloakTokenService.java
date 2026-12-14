package ru.rozhi.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import ru.rozhi.service.dto.KeycloakTokenResponse;
import ru.rozhi.configuration.KeycloakProperties;

import java.time.Instant;

@Service
public class KeycloakTokenService {

    @Autowired
    private KeycloakProperties keycloakProperties;

    private final RestClient restClient = RestClient.create() ;

    private String accessToken;
    private Instant expiresAt;

    public synchronized String getAccessToken() {

        if (accessToken != null
                && expiresAt != null
                && Instant.now().plusSeconds(30).isBefore(expiresAt)) {
            return accessToken;
        }

        MultiValueMap<String, String> body =
                new LinkedMultiValueMap<>();

        body.add("client_id", keycloakProperties.getClientId());
        body.add("client_secret", keycloakProperties.getClientSecret());
        body.add("grant_type", "client_credentials");

        KeycloakTokenResponse response = restClient.post()
                .uri(keycloakProperties.getUrl()
                        + "/realms/" + keycloakProperties.getRealm()
                        + "/protocol/openid-connect/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(body)
                .retrieve()
                .body(KeycloakTokenResponse.class);

        if (response == null || response.accessToken() == null) {
            throw new IllegalStateException(
                    "Keycloak не вернул access token"
            );
        }

        accessToken = response.accessToken();

        expiresAt = Instant.now()
                .plusSeconds(response.expiresIn());

        return accessToken;
    }
}
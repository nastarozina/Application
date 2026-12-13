package ru.rozhi.client;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;
import org.springframework.web.service.registry.ImportHttpServices;
import ru.rozhi.exception.ExternalException;
import ru.rozhi.service.KeycloakTokenService;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Configuration
@ImportHttpServices(
        group = "keycloak",
        types = KeycloakAdminClient.class
)
public class HttpClientConfig {

    @Autowired
    private ObjectMapper objectMapper;

    @Bean
    RestClientCustomizer restClientExceptionCustomizer() {
        return restClientBuilder ->
                restClientBuilder.defaultStatusHandler(
                        HttpStatusCode::isError,
                        (_, response) -> {
                            JsonNode errorResponse = objectMapper.readTree(response.getBody());

                            String message = errorResponse.has("error")
                                    ? errorResponse.get("error").asString()
                                    : errorResponse.path("message").asString();

                            throw new ExternalException(
                                    errorResponse.path("code").asString(),
                                    message
                            );
                        }
                );
    }

    @Bean
    RestClientHttpServiceGroupConfigurer keycloakTokenConfigurer(
            KeycloakTokenService tokenService
    ) {
        return groups -> groups.forEachClient((group, clientBuilder) -> {

            if ("keycloak".equals(group.name())) {

                clientBuilder.requestInterceptor(
                        (request, body, execution) -> {

                            String token = tokenService.getAccessToken();

                            request.getHeaders().setBearerAuth(token);

                            return execution.execute(request, body);
                        }
                );
            }
        });
    }

}
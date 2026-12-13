package ru.rozhi;

import com.github.tomakehurst.wiremock.client.WireMock;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.wiremock.spring.EnableWireMock;
import ru.rozhi.controller.dto.CredentialRepresentation;
import ru.rozhi.controller.dto.UserCreateRequest;
import ru.rozhi.controller.dto.UserUpdateRequest;
import ru.rozhi.service.dto.KeycloakUserResponse;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.findAll;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@EnableWireMock
class UserControllerTest {

    private static final String USER_ID = "user-1";
    private static final String OTHER_USER_ID = "user-2";
    private static final String USER_PATH = "/{id}";
    private static final String USER_HEADER = "X-User-Id";
    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";
    private static final String CODE_PATH = "$.code";

    private static final String EMAIL_DOMAIN = "@test.ru";
    private static final String FIRST_NAME = "Иван";
    private static final String LAST_NAME = "Иванов";
    private static final String OTHER_FIRST_NAME = "Пётр";
    private static final String OTHER_LAST_NAME = "Петров";
    private static final String UPDATED_EMAIL = "updated@test.ru";
    private static final String UPDATED_LAST_NAME = "Обновлённый";

    private static final String TOKEN = "test-token";
    private static final String TOKEN_URL = "/realms/test/protocol/openid-connect/token";
    private static final String USERS_URL = "/admin/realms/test/users";
    private static final String USER_URL = USERS_URL + "/" + USER_ID;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @BeforeEach
    void stubKeycloak() {
        // KeycloakTokenService получает токен до первого запроса к admin API
        WireMock.stubFor(WireMock.post(urlEqualTo(TOKEN_URL))
                .willReturn(okJson("""
                        {"access_token":"%s","expires_in":3600}
                        """.formatted(TOKEN))));

        // Все запросы к Keycloak должны прийти с полученным токеном
        WireMock.stubFor(WireMock.post(urlEqualTo(USERS_URL))
                .withHeader(AUTHORIZATION_HEADER, equalTo(BEARER_PREFIX + TOKEN))
                .willReturn(aResponse().withStatus(204)));

        WireMock.stubFor(WireMock.put(urlEqualTo(USER_URL))
                .withHeader(AUTHORIZATION_HEADER, equalTo(BEARER_PREFIX + TOKEN))
                .willReturn(aResponse().withStatus(204)));

        WireMock.stubFor(WireMock.delete(urlEqualTo(USER_URL))
                .withHeader(AUTHORIZATION_HEADER, equalTo(BEARER_PREFIX + TOKEN))
                .willReturn(aResponse().withStatus(204)));
    }

    private KeycloakUserResponse keycloakUser(
            String id,
            String firstName,
            String lastName
    ) {
        return new KeycloakUserResponse(
                id,
                id,
                id + EMAIL_DOMAIN,
                firstName,
                lastName,
                true
        );
    }

    private void stubUsers(KeycloakUserResponse... users) {
        WireMock.stubFor(WireMock.get(urlEqualTo(USERS_URL))
                .withHeader(AUTHORIZATION_HEADER, equalTo(BEARER_PREFIX + TOKEN))
                .willReturn(okJson(objectMapper.writeValueAsString(List.of(users)))));
    }

    private String body(Object request) {
        return objectMapper.writeValueAsString(request);
    }

    private int requestsCount(com.github.tomakehurst.wiremock.matching.RequestPatternBuilder pattern) {
        return findAll(pattern).size();
    }

    @Test
    @DisplayName("GET / — возвращает всех пользователей")
    void shouldReturnAllUsers() throws Exception {
        stubUsers(
                keycloakUser(USER_ID, FIRST_NAME, LAST_NAME),
                keycloakUser(OTHER_USER_ID, OTHER_FIRST_NAME, OTHER_LAST_NAME)
        );

        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(USER_ID))
                .andExpect(jsonPath("$[0].email").value(USER_ID + EMAIL_DOMAIN))
                .andExpect(jsonPath("$[0].firstName").value(FIRST_NAME))
                .andExpect(jsonPath("$[0].lastName").value(LAST_NAME))
                .andExpect(jsonPath("$[1].id").value(OTHER_USER_ID));

        assertEquals(
                1,
                requestsCount(getRequestedFor(urlEqualTo(USERS_URL))),
                "GET / должен один раз сходить в Keycloak за списком пользователей"
        );
    }

    @Test
    @DisplayName("GET /{id} — возвращает пользователя по id")
    void shouldReturnUserById() throws Exception {
        stubUsers(
                keycloakUser(USER_ID, FIRST_NAME, LAST_NAME),
                keycloakUser(OTHER_USER_ID, OTHER_FIRST_NAME, OTHER_LAST_NAME)
        );

        mockMvc.perform(get(USER_PATH, OTHER_USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(OTHER_USER_ID))
                .andExpect(jsonPath("$.email").value(OTHER_USER_ID + EMAIL_DOMAIN))
                .andExpect(jsonPath("$.firstName").value(OTHER_FIRST_NAME))
                .andExpect(jsonPath("$.lastName").value(OTHER_LAST_NAME));

        assertEquals(
                1,
                requestsCount(getRequestedFor(urlEqualTo(USERS_URL))),
                "GET /{id} должен один раз сходить в Keycloak за списком пользователей"
        );
    }

    @Test
    @DisplayName("GET /{id} — 404, если пользователя нет")
    void shouldReturn404WhenUserNotFound() throws Exception {
        stubUsers(keycloakUser(OTHER_USER_ID, OTHER_FIRST_NAME, OTHER_LAST_NAME));

        mockMvc.perform(get(USER_PATH, USER_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath(CODE_PATH).value("USER_NOT_FOUND"));

        assertEquals(
                1,
                requestsCount(getRequestedFor(urlEqualTo(USERS_URL))),
                "Пользователь ищется в списке, полученном из Keycloak"
        );
    }

    @Test
    @DisplayName("POST / — создаёт пользователя")
    void shouldCreateUser() throws Exception {
        UserCreateRequest request = new UserCreateRequest(
                "new-user",
                "new" + EMAIL_DOMAIN,
                "Новый",
                "Пользователь",
                true,
                List.of(new CredentialRepresentation("password", "qwerty", false))
        );

        mockMvc.perform(post("/")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(request)))
                .andExpect(status().isOk());

        assertEquals(
                1,
                requestsCount(WireMock.postRequestedFor(urlEqualTo(USERS_URL))),
                "POST / должен один раз создать пользователя в Keycloak"
        );
    }

    @Test
    @DisplayName("PUT /{id} — обновляет своего пользователя")
    void shouldUpdateUser() throws Exception {
        stubUsers(keycloakUser(USER_ID, FIRST_NAME, LAST_NAME));

        UserUpdateRequest request = new UserUpdateRequest(
                UPDATED_EMAIL,
                FIRST_NAME,
                UPDATED_LAST_NAME
        );

        mockMvc.perform(put(USER_PATH, USER_ID)
                        .header(USER_HEADER, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(request)))
                .andExpect(status().isOk());

        assertEquals(
                1,
                requestsCount(putRequestedFor(urlEqualTo(USER_URL))),
                "PUT /{id} должен один раз обновить пользователя в Keycloak"
        );
    }

    @Test
    @DisplayName("PUT /{id} — 403 при обновлении чужого пользователя")
    void shouldReturn403WhenUpdatingForeignUser() throws Exception {
        stubUsers(keycloakUser(USER_ID, FIRST_NAME, LAST_NAME));

        UserUpdateRequest request = new UserUpdateRequest(
                UPDATED_EMAIL,
                FIRST_NAME,
                UPDATED_LAST_NAME
        );

        mockMvc.perform(put(USER_PATH, USER_ID)
                        .header(USER_HEADER, OTHER_USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(request)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath(CODE_PATH).value("USER_FORBIDDEN"));

        assertEquals(
                0,
                requestsCount(putRequestedFor(urlEqualTo(USER_URL))),
                "Запрос в Keycloak на обновление не должен уходить"
        );
    }

    @Test
    @DisplayName("PUT /{id} — 404, если пользователя нет")
    void shouldReturn404WhenUpdatingUnknownUser() throws Exception {
        stubUsers();

        UserUpdateRequest request = new UserUpdateRequest(
                UPDATED_EMAIL,
                FIRST_NAME,
                UPDATED_LAST_NAME
        );

        mockMvc.perform(put(USER_PATH, USER_ID)
                        .header(USER_HEADER, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(request)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath(CODE_PATH).value("USER_NOT_FOUND"));

        assertEquals(
                0,
                requestsCount(putRequestedFor(urlEqualTo(USER_URL))),
                "Запрос в Keycloak на обновление не должен уходить"
        );
    }

    @Test
    @DisplayName("PUT /{id} — 400 без заголовка X-User-Id")
    void shouldReturn400WhenUserHeaderIsMissing() throws Exception {
        UserUpdateRequest request = new UserUpdateRequest(
                UPDATED_EMAIL,
                FIRST_NAME,
                UPDATED_LAST_NAME
        );

        mockMvc.perform(put(USER_PATH, USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(CODE_PATH).value("INVALID_REQUEST"));

        assertEquals(
                0,
                requestsCount(putRequestedFor(urlEqualTo(USER_URL))),
                "Без заголовка X-User-Id запрос в Keycloak не должен уходить"
        );
    }

    @Test
    @DisplayName("DELETE /{id} — удаляет пользователя")
    void shouldDeleteUser() throws Exception {
        stubUsers(keycloakUser(USER_ID, FIRST_NAME, LAST_NAME));

        mockMvc.perform(delete(USER_PATH, USER_ID))
                .andExpect(status().isOk());

        assertEquals(
                1,
                requestsCount(WireMock.deleteRequestedFor(urlEqualTo(USER_URL))),
                "DELETE /{id} должен один раз удалить пользователя в Keycloak"
        );
    }

    @Test
    @DisplayName("DELETE /{id} — 404, если пользователя нет")
    void shouldReturn404WhenDeletingUnknownUser() throws Exception {
        stubUsers();

        mockMvc.perform(delete(USER_PATH, USER_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath(CODE_PATH).value("USER_NOT_FOUND"));

        assertEquals(
                0,
                requestsCount(WireMock.deleteRequestedFor(urlEqualTo(USER_URL))),
                "Если пользователя нет, запрос в Keycloak на удаление не должен уходить"
        );
    }
}

package com.food.mall.traceability.infrastructure.exceptionhandler;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SecurityErrorHandlerTest {

    private static final String UNAUTHORIZED_MESSAGE = "Debes iniciar sesión para acceder a este recurso";
    private static final String FORBIDDEN_MESSAGE = "No tienes permisos para realizar esta acción";
    private static final String UTF_8 = "UTF-8";
    private static final String STATUS_FIELD = "status";
    private static final String MESSAGE_FIELD = "message";
    private static final String ERRORS_FIELD = "errors";
    private static final String TIMESTAMP_FIELD = "timestamp";

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();
    private static final InsufficientAuthenticationException NO_TOKEN =
            new InsufficientAuthenticationException("no token");
    private static final AccessDeniedException ACCESS_DENIED = new AccessDeniedException("denied");

    private final SecurityErrorHandler securityErrorHandler = new SecurityErrorHandler(JSON_MAPPER);

    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final MockHttpServletResponse response = new MockHttpServletResponse();

    @Test
    void commenceShouldWriteUnauthorizedErrorResponse() throws Exception {
        securityErrorHandler.commence(request, response, NO_TOKEN);

        JsonNode body = readBody();
        assertJsonResponse(HttpStatus.UNAUTHORIZED);
        assertEquals(HttpStatus.UNAUTHORIZED.value(), body.get(STATUS_FIELD).asInt());
        assertEquals(UNAUTHORIZED_MESSAGE, body.get(MESSAGE_FIELD).asString());
        assertTrue(body.get(ERRORS_FIELD).isEmpty());
        assertTrue(body.has(TIMESTAMP_FIELD));
    }

    @Test
    void handleShouldWriteForbiddenErrorResponse() throws Exception {
        securityErrorHandler.handle(request, response, ACCESS_DENIED);

        JsonNode body = readBody();
        assertJsonResponse(HttpStatus.FORBIDDEN);
        assertEquals(HttpStatus.FORBIDDEN.value(), body.get(STATUS_FIELD).asInt());
        assertEquals(FORBIDDEN_MESSAGE, body.get(MESSAGE_FIELD).asString());
    }

    @Test
    void responseShouldBeEncodedInUtf8() throws Exception {
        securityErrorHandler.commence(request, response, NO_TOKEN);

        // the message has accents ("sesión"), so the charset matters
        assertEquals(UTF_8, response.getCharacterEncoding());
    }

    private JsonNode readBody() throws Exception {
        return JSON_MAPPER.readTree(response.getContentAsString());
    }

    private void assertJsonResponse(HttpStatus expectedStatus) {
        assertEquals(expectedStatus.value(), response.getStatus());
        assertNotNull(response.getContentType());
        assertTrue(response.getContentType().startsWith(MediaType.APPLICATION_JSON_VALUE));
    }
}

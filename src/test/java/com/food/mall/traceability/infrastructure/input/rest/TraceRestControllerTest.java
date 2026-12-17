package com.food.mall.traceability.infrastructure.input.rest;

import com.food.mall.traceability.application.dto.builder.request.TraceRequestDtoTestBuilder;
import com.food.mall.traceability.application.dto.builder.response.EmployeeAverageResponseDtoTestBuilder;
import com.food.mall.traceability.application.dto.builder.response.OrderDurationResponseDtoTestBuilder;
import com.food.mall.traceability.application.dto.builder.response.TraceResponseDtoTestBuilder;
import com.food.mall.traceability.application.dto.request.TraceRequestDto;
import com.food.mall.traceability.domain.model.builder.StatusChangeModelTestBuilder;
import com.food.mall.traceability.domain.usecase.TraceUseCase;
import com.food.mall.traceability.application.handler.ITraceHandler;
import com.food.mall.traceability.infrastructure.configuration.security.SecurityConfig;
import com.food.mall.traceability.infrastructure.exceptionhandler.SecurityErrorHandler;
import com.food.mall.traceability.infrastructure.out.dynamodb.exception.GetTraceException;
import com.food.mall.traceability.infrastructure.out.dynamodb.exception.TracePersistenceException;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TraceRestController.class)
@Import({SecurityConfig.class, SecurityErrorHandler.class})
// every request is authenticated unless the test says otherwise (any role is accepted)
@WithMockUser
class TraceRestControllerTest {

    private static final String TRACES_URL = "/api/v1/traces";
    private static final String CLIENT_TRACES_URL = "/api/v1/traces/restaurants/{restaurantId}";
    private static final Long RESTAURANT_ID = 3L;
    private static final String CLIENT_ID = "12";
    private static final String CLIENT_ROLE = "CLIENT";
    private static final String OWNER_ROLE = "OWNER";
    private static final String OWNER_ID = "2";
    private static final Long EMPLOYEE_ID = 7L;
    private static final String ORDER_DURATIONS_URL = "/api/v1/traces/restaurants/{restaurantId}/orders";
    private static final String EMPLOYEE_AVERAGE_URL = "/api/v1/traces/restaurants/{restaurantId}/employees/{employeeId}";
    private static final String EMPLOYEE_RANKING_URL = "/api/v1/traces/restaurants/{restaurantId}/employees";
    private static final String INVALID_EMPLOYEE_ID_MESSAGE = "El parámetro 'employeeId' tiene un formato inválido";
    private static final String FORBIDDEN_MESSAGE = "No tienes permisos para realizar esta acción";
    private static final String QUERY_ERROR_MESSAGE = "No se pudo consultar la trazabilidad de los pedidos";
    private static final String INVALID_RESTAURANT_ID_MESSAGE = "El parámetro 'restaurantId' tiene un formato inválido";

    private static final String VALIDATION_ERROR_MESSAGE = "La solicitud tiene datos inválidos";
    private static final String MALFORMED_REQUEST_MESSAGE = "El cuerpo de la solicitud no es válido o tiene un formato incorrecto";
    private static final String INTERNAL_ERROR_MESSAGE = "Ocurrió un error inesperado";
    private static final String PERSISTENCE_ERROR_MESSAGE = "No se pudo guardar la trazabilidad del pedido";

    private static final String ORDER_ID_REQUIRED_MESSAGE = "El id del pedido es obligatorio";
    private static final String ORDER_ID_POSITIVE_MESSAGE = "El id del pedido debe ser mayor a 0";
    private static final String RESTAURANT_ID_REQUIRED_MESSAGE = "El id del restaurante es obligatorio";
    private static final String RESTAURANT_ID_POSITIVE_MESSAGE = "El id del restaurante debe ser mayor a 0";
    private static final String CLIENT_ID_REQUIRED_MESSAGE = "El id del cliente es obligatorio";
    private static final String CLIENT_ID_POSITIVE_MESSAGE = "El id del cliente debe ser mayor a 0";
    private static final String OWNER_ID_REQUIRED_MESSAGE = "El id del propietario es obligatorio";
    private static final String OWNER_ID_POSITIVE_MESSAGE = "El id del propietario debe ser mayor a 0";
    private static final String EMPLOYEE_ID_POSITIVE_MESSAGE = "El id del empleado debe ser mayor a 0";
    private static final String STATUS_REQUIRED_MESSAGE = "El estado es obligatorio";
    private static final String INIT_AT_REQUIRED_MESSAGE = "La fecha de creación del pedido es obligatoria";
    private static final String UNAUTHORIZED_MESSAGE = "Debes iniciar sesión para acceder a este recurso";

    // the JwtDecoder is mocked, so the text of the token is never verified
    private static final String INVALID_TOKEN = "invalid.jwt.token";
    private static final String BEARER_PREFIX = "Bearer ";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ITraceHandler traceHandler;
    // replaces the real decoder of JwtConfig (not loaded by @WebMvcTest)
    @MockitoBean
    private JwtDecoder jwtDecoder;

    private ResultActions postTrace(String json) throws Exception {
        return mockMvc.perform(post(TRACES_URL)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    // @Captor does not work in @WebMvcTest, so the captor is created by hand
    private TraceRequestDto captureRequest() {
        ArgumentCaptor<TraceRequestDto> captor = ArgumentCaptor.forClass(TraceRequestDto.class);
        verify(traceHandler).saveStatusChange(captor.capture());
        return captor.getValue();
    }

    // ---------- 401 ----------

    @Test
    @WithAnonymousUser
    void saveStatusChangeShouldReturn401WithoutToken() throws Exception {
        postTrace(TraceRequestDtoTestBuilder.aTraceRequest().toJson())
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(traceHandler, never()).saveStatusChange(any());
    }

    @Test
    @WithAnonymousUser
    void saveStatusChangeShouldReturn401WhenTheTokenIsInvalid() throws Exception {
        when(jwtDecoder.decode(INVALID_TOKEN)).thenThrow(new BadJwtException("invalid signature"));

        mockMvc.perform(post(TRACES_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TraceRequestDtoTestBuilder.aTraceRequest().toJson())
                        .header(HttpHeaders.AUTHORIZATION, BEARER_PREFIX + INVALID_TOKEN))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

        verify(traceHandler, never()).saveStatusChange(any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"CLIENT", "EMPLOYEE", "OWNER", "ADMINISTRATOR"})
    void saveStatusChangeShouldAcceptAnyRole(String role) throws Exception {
        mockMvc.perform(post(TRACES_URL)
                        .with(user("7").roles(role))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(TraceRequestDtoTestBuilder.aTraceRequest().toJson()))
                .andExpect(status().isNoContent());
    }

    // ---------- 204 ----------

    @Test
    void saveStatusChangeShouldReturn204WithoutBody() throws Exception {
        postTrace(TraceRequestDtoTestBuilder.aTraceRequest().toJson())
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void saveStatusChangeShouldPassTheFirstStatusToTheHandlerWithNullEmployeeAndEndAt() throws Exception {
        postTrace(TraceRequestDtoTestBuilder.aTraceRequest().toJson());

        TraceRequestDto request = captureRequest();
        assertEquals(1L, request.orderId());
        assertEquals(3L, request.restaurantId());
        assertEquals(12L, request.clientId());
        assertEquals(2L, request.ownerId());
        assertNull(request.employeeId());
        assertEquals("PENDING", request.status());
        // Jackson moves the date to UTC: compare instants, not equals()
        assertTrue(TraceRequestDtoTestBuilder.INIT_AT.isEqual(request.initAt()));
        assertNull(request.endAt());
    }

    @Test
    void saveStatusChangeShouldPassTheEmployeeAndEndAtWhenTheOrderIsDelivered() throws Exception {
        postTrace(TraceRequestDtoTestBuilder.aDeliveredRequest().toJson())
                .andExpect(status().isNoContent());

        TraceRequestDto request = captureRequest();
        assertEquals(7L, request.employeeId());
        assertEquals("DELIVERED", request.status());
        assertTrue(TraceRequestDtoTestBuilder.END_AT.isEqual(request.endAt()));
    }

    @Test
    void saveStatusChangeShouldAcceptAnyStatusText() throws Exception {
        // the status is not validated against a list of values
        postTrace(TraceRequestDtoTestBuilder.aTraceRequest().withStatus("ANY_STATUS").toJson())
                .andExpect(status().isNoContent());

        assertEquals("ANY_STATUS", captureRequest().status());
    }

    @Test
    void saveStatusChangeShouldAcceptDatesWithOnlyTheOffset() throws Exception {
        String json = TraceRequestDtoTestBuilder.aTraceRequest().toJson()
                .replace("2026-12-11T15:00:00.000000000-05:00[America/Bogota]", "2026-12-11T15:00:00-05:00");

        postTrace(json).andExpect(status().isNoContent());

        assertTrue(TraceRequestDtoTestBuilder.INIT_AT.isEqual(captureRequest().initAt()));
    }

    // ---------- 400 validation ----------

    @Test
    void saveStatusChangeShouldReturn400WithEveryRequiredFieldWhenTheyAreNull() throws Exception {
        String json = TraceRequestDtoTestBuilder.aTraceRequest()
                .withOrderId(null)
                .withRestaurantId(null)
                .withClientId(null)
                .withOwnerId(null)
                .withStatus(null)
                .withInitAt(null)
                .toJson();

        postTrace(json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                .andExpect(jsonPath("$.errors.orderId").value(ORDER_ID_REQUIRED_MESSAGE))
                .andExpect(jsonPath("$.errors.restaurantId").value(RESTAURANT_ID_REQUIRED_MESSAGE))
                .andExpect(jsonPath("$.errors.clientId").value(CLIENT_ID_REQUIRED_MESSAGE))
                .andExpect(jsonPath("$.errors.ownerId").value(OWNER_ID_REQUIRED_MESSAGE))
                .andExpect(jsonPath("$.errors.status").value(STATUS_REQUIRED_MESSAGE))
                .andExpect(jsonPath("$.errors.initAt").value(INIT_AT_REQUIRED_MESSAGE))
                .andExpect(jsonPath("$.errors.employeeId").doesNotExist())
                .andExpect(jsonPath("$.errors.endAt").doesNotExist());

        verify(traceHandler, never()).saveStatusChange(any());
    }

    @ParameterizedTest
    @ValueSource(longs = {0L, -1L})
    void saveStatusChangeShouldReturn400WhenTheIdsAreNotPositive(Long invalidId) throws Exception {
        String json = TraceRequestDtoTestBuilder.aTraceRequest()
                .withOrderId(invalidId)
                .withRestaurantId(invalidId)
                .withClientId(invalidId)
                .withOwnerId(invalidId)
                .withEmployeeId(invalidId)
                .toJson();

        postTrace(json)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.orderId").value(ORDER_ID_POSITIVE_MESSAGE))
                .andExpect(jsonPath("$.errors.restaurantId").value(RESTAURANT_ID_POSITIVE_MESSAGE))
                .andExpect(jsonPath("$.errors.clientId").value(CLIENT_ID_POSITIVE_MESSAGE))
                .andExpect(jsonPath("$.errors.ownerId").value(OWNER_ID_POSITIVE_MESSAGE))
                .andExpect(jsonPath("$.errors.employeeId").value(EMPLOYEE_ID_POSITIVE_MESSAGE));

        verify(traceHandler, never()).saveStatusChange(any());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void saveStatusChangeShouldReturn400WhenTheStatusIsNullOrBlank(String blankStatus) throws Exception {
        postTrace(TraceRequestDtoTestBuilder.aTraceRequest().withStatus(blankStatus).toJson())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.status").value(STATUS_REQUIRED_MESSAGE));

        verify(traceHandler, never()).saveStatusChange(any());
    }

    // ---------- 400 malformed ----------

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"orderId\": \"abc\", \"restaurantId\": 3, \"clientId\": 12, \"ownerId\": 2, \"status\": \"PENDING\","
                    + " \"initAt\": \"2026-12-11T15:00:00-05:00\"}",
            "{\"orderId\": 1, \"restaurantId\": 3, \"clientId\": 12, \"ownerId\": 2, \"status\": \"PENDING\","
                    + " \"initAt\": \"11/12/2026 15:00\"}",
            "{\"orderId\": 1,",
            ""
    })
    void saveStatusChangeShouldReturn400WhenTheBodyIsMalformed(String malformedJson) throws Exception {
        postTrace(malformedJson)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(MALFORMED_REQUEST_MESSAGE))
                .andExpect(jsonPath("$.errors").isEmpty());

        verify(traceHandler, never()).saveStatusChange(any());
    }

    // ---------- 503 / 500 ----------

    @Test
    void saveStatusChangeShouldReturn503WhenDynamoDbFails() throws Exception {
        doThrow(new TracePersistenceException(PERSISTENCE_ERROR_MESSAGE, new RuntimeException("aws")))
                .when(traceHandler).saveStatusChange(any());

        postTrace(TraceRequestDtoTestBuilder.aTraceRequest().toJson())
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value(PERSISTENCE_ERROR_MESSAGE));
    }

    @Test
    void saveStatusChangeShouldReturn500WithoutDetailsOnUnexpectedErrors() throws Exception {
        doThrow(new IllegalStateException("internal detail")).when(traceHandler).saveStatusChange(any());

        postTrace(TraceRequestDtoTestBuilder.aTraceRequest().toJson())
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value(INTERNAL_ERROR_MESSAGE));
    }

    // ---------- GET /restaurants/{restaurantId} ----------

    @Nested
    // every test of this endpoint runs as the client with id CLIENT_ID
    @WithMockUser(username = CLIENT_ID, roles = CLIENT_ROLE)
    class GetClientTraces {

        private ResultActions getClientTraces(String restaurantId) throws Exception {
            return mockMvc.perform(get(CLIENT_TRACES_URL, restaurantId));
        }

        @Test
        void getClientTracesShouldReturn200WithTheTracesOfTheHandler() throws Exception {
            when(traceHandler.getClientTraces(RESTAURANT_ID)).thenReturn(List.of(
                    TraceResponseDtoTestBuilder.aDeliveredTraceResponse().withOrderId(2L).build(),
                    TraceResponseDtoTestBuilder.aTraceResponse().build()));

            getClientTraces(String.valueOf(RESTAURANT_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].orderId").value(2))
                    .andExpect(jsonPath("$[0].endAt").exists())
                    .andExpect(jsonPath("$[1].orderId").value(1))
                    .andExpect(jsonPath("$[1].history[0].status").value(StatusChangeModelTestBuilder.STATUS));

            verify(traceHandler).getClientTraces(RESTAURANT_ID);
        }

        @Test
        void getClientTracesShouldReturn200WithAnEmptyListWhenThereAreNoTraces() throws Exception {
            when(traceHandler.getClientTraces(RESTAURANT_ID)).thenReturn(List.of());

            getClientTraces(String.valueOf(RESTAURANT_ID))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "-1"})
        void getClientTracesShouldReturn400WhenTheRestaurantIdIsNotPositive(String restaurantId) throws Exception {
            getClientTraces(restaurantId)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                    .andExpect(jsonPath("$.errors.restaurantId").value(RESTAURANT_ID_POSITIVE_MESSAGE));

            verify(traceHandler, never()).getClientTraces(any());
        }

        @Test
        void getClientTracesShouldReturn400WhenTheRestaurantIdIsNotANumber() throws Exception {
            getClientTraces("abc")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(INVALID_RESTAURANT_ID_MESSAGE));

            verify(traceHandler, never()).getClientTraces(any());
        }

        @Test
        @WithAnonymousUser
        void getClientTracesShouldReturn401WithoutToken() throws Exception {
            mockMvc.perform(get(CLIENT_TRACES_URL, RESTAURANT_ID))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

            verify(traceHandler, never()).getClientTraces(any());
        }

        @ParameterizedTest
        @ValueSource(strings = {"OWNER", "EMPLOYEE", "ADMINISTRATOR"})
        void getClientTracesShouldReturn403WhenTheUserIsNotAClient(String role) throws Exception {
            // the role changes on each run, so this request replaces the user of @WithMockUser
            mockMvc.perform(get(CLIENT_TRACES_URL, RESTAURANT_ID).with(user(CLIENT_ID).roles(role)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

            verify(traceHandler, never()).getClientTraces(any());
        }

        @Test
        void getClientTracesShouldReturn503WhenDynamoDbFails() throws Exception {
            when(traceHandler.getClientTraces(RESTAURANT_ID))
                    .thenThrow(new GetTraceException(QUERY_ERROR_MESSAGE, new RuntimeException("aws")));

            getClientTraces(String.valueOf(RESTAURANT_ID))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.message").value(QUERY_ERROR_MESSAGE));
        }

    }

    // ---------- GET /restaurants/{restaurantId}/orders ----------

    @Nested
    // every test of this endpoint runs as the owner with id OWNER_ID
    @WithMockUser(username = OWNER_ID, roles = OWNER_ROLE)
    class GetOrderDurations {

        private ResultActions getOrderDurations(String restaurantId) throws Exception {
            return mockMvc.perform(get(ORDER_DURATIONS_URL, restaurantId));
        }

        @Test
        void getOrderDurationsShouldReturn200WithTheDurationsInMinutesAndSeconds() throws Exception {
            when(traceHandler.getOrderDurations(RESTAURANT_ID)).thenReturn(List.of(
                    OrderDurationResponseDtoTestBuilder.anOrderDurationResponse().withOrderId(2L).build(),
                    OrderDurationResponseDtoTestBuilder.anOrderDurationResponse().build()));

            getOrderDurations(String.valueOf(RESTAURANT_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].orderId").value(2))
                    .andExpect(jsonPath("$[0].employeeId").value(EMPLOYEE_ID))
                    .andExpect(jsonPath("$[0].status").value(TraceUseCase.READY_STATUS))
                    .andExpect(jsonPath("$[0].initAt").exists())
                    .andExpect(jsonPath("$[0].endAt").exists())
                    .andExpect(jsonPath("$[0].duration.minutes").value(40))
                    .andExpect(jsonPath("$[0].duration.seconds").value(0))
                    .andExpect(jsonPath("$[1].orderId").value(1));

            verify(traceHandler).getOrderDurations(RESTAURANT_ID);
        }

        @Test
        void getOrderDurationsShouldLeaveOutTheFieldsThatAreNull() throws Exception {
            when(traceHandler.getOrderDurations(RESTAURANT_ID)).thenReturn(List.of(
                    OrderDurationResponseDtoTestBuilder.anOrderDurationResponse()
                            .withEmployeeId(null).withEndAt(null).withDuration(null).build()));

            getOrderDurations(String.valueOf(RESTAURANT_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].orderId").value(1))
                    .andExpect(jsonPath("$[0].employeeId").doesNotExist())
                    .andExpect(jsonPath("$[0].endAt").doesNotExist())
                    .andExpect(jsonPath("$[0].duration").doesNotExist());
        }

        @Test
        void getOrderDurationsShouldReturn200WithAnEmptyListWhenThereAreNoOrders() throws Exception {
            when(traceHandler.getOrderDurations(RESTAURANT_ID)).thenReturn(List.of());

            getOrderDurations(String.valueOf(RESTAURANT_ID))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "-1"})
        void getOrderDurationsShouldReturn400WhenTheRestaurantIdIsNotPositive(String restaurantId) throws Exception {
            getOrderDurations(restaurantId)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                    .andExpect(jsonPath("$.errors.restaurantId").value(RESTAURANT_ID_POSITIVE_MESSAGE));

            verify(traceHandler, never()).getOrderDurations(any());
        }

        @Test
        void getOrderDurationsShouldReturn400WhenTheRestaurantIdIsNotANumber() throws Exception {
            getOrderDurations("abc")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(INVALID_RESTAURANT_ID_MESSAGE));

            verify(traceHandler, never()).getOrderDurations(any());
        }

        @Test
        @WithAnonymousUser
        void getOrderDurationsShouldReturn401WithoutToken() throws Exception {
            mockMvc.perform(get(ORDER_DURATIONS_URL, RESTAURANT_ID))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

            verify(traceHandler, never()).getOrderDurations(any());
        }

        @ParameterizedTest
        @ValueSource(strings = {"CLIENT", "EMPLOYEE", "ADMINISTRATOR"})
        void getOrderDurationsShouldReturn403WhenTheUserIsNotAnOwner(String role) throws Exception {
            // the role changes on each run, so this request replaces the user of @WithMockUser
            mockMvc.perform(get(ORDER_DURATIONS_URL, RESTAURANT_ID).with(user(OWNER_ID).roles(role)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

            verify(traceHandler, never()).getOrderDurations(any());
        }

        @Test
        void getOrderDurationsShouldReturn503WhenDynamoDbFails() throws Exception {
            when(traceHandler.getOrderDurations(RESTAURANT_ID))
                    .thenThrow(new GetTraceException(QUERY_ERROR_MESSAGE, new RuntimeException("aws")));

            getOrderDurations(String.valueOf(RESTAURANT_ID))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.message").value(QUERY_ERROR_MESSAGE));
        }

    }

    // ---------- GET /restaurants/{restaurantId}/employees/{employeeId} ----------

    @Nested
    // every test of this endpoint runs as the owner with id OWNER_ID
    @WithMockUser(username = OWNER_ID, roles = OWNER_ROLE)
    class GetEmployeeAverage {

        private ResultActions getEmployeeAverage(String restaurantId, String employeeId) throws Exception {
            return mockMvc.perform(get(EMPLOYEE_AVERAGE_URL, restaurantId, employeeId));
        }

        @Test
        void getEmployeeAverageShouldReturn200WithTheAverageInMinutesAndSeconds() throws Exception {
            when(traceHandler.getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID))
                    .thenReturn(EmployeeAverageResponseDtoTestBuilder.anEmployeeAverageResponse().build());

            getEmployeeAverage(String.valueOf(RESTAURANT_ID), String.valueOf(EMPLOYEE_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.employeeId").value(EMPLOYEE_ID))
                    .andExpect(jsonPath("$.finishedOrders").value(1))
                    .andExpect(jsonPath("$.averageDuration.minutes").value(40))
                    .andExpect(jsonPath("$.averageDuration.seconds").value(0));

            verify(traceHandler).getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID);
        }

        @Test
        void getEmployeeAverageShouldReturn200WithoutAverageWhenNoOrderWentThroughReady() throws Exception {
            when(traceHandler.getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID))
                    .thenReturn(EmployeeAverageResponseDtoTestBuilder.anEmployeeWithoutAverageResponse().build());

            getEmployeeAverage(String.valueOf(RESTAURANT_ID), String.valueOf(EMPLOYEE_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.employeeId").value(EMPLOYEE_ID))
                    .andExpect(jsonPath("$.finishedOrders").value(0))
                    .andExpect(jsonPath("$.averageDuration").value(nullValue()));
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "-1"})
        void getEmployeeAverageShouldReturn400WhenTheRestaurantIdIsNotPositive(String restaurantId) throws Exception {
            getEmployeeAverage(restaurantId, String.valueOf(EMPLOYEE_ID))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                    .andExpect(jsonPath("$.errors.restaurantId").value(RESTAURANT_ID_POSITIVE_MESSAGE));

            verify(traceHandler, never()).getEmployeeAverage(any(), any());
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "-1"})
        void getEmployeeAverageShouldReturn400WhenTheEmployeeIdIsNotPositive(String employeeId) throws Exception {
            getEmployeeAverage(String.valueOf(RESTAURANT_ID), employeeId)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                    .andExpect(jsonPath("$.errors.employeeId").value(EMPLOYEE_ID_POSITIVE_MESSAGE));

            verify(traceHandler, never()).getEmployeeAverage(any(), any());
        }

        @Test
        void getEmployeeAverageShouldReturn400WhenTheEmployeeIdIsNotANumber() throws Exception {
            getEmployeeAverage(String.valueOf(RESTAURANT_ID), "abc")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(INVALID_EMPLOYEE_ID_MESSAGE));

            verify(traceHandler, never()).getEmployeeAverage(any(), any());
        }

        @Test
        @WithAnonymousUser
        void getEmployeeAverageShouldReturn401WithoutToken() throws Exception {
            mockMvc.perform(get(EMPLOYEE_AVERAGE_URL, RESTAURANT_ID, EMPLOYEE_ID))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

            verify(traceHandler, never()).getEmployeeAverage(any(), any());
        }

        @ParameterizedTest
        @ValueSource(strings = {"CLIENT", "EMPLOYEE", "ADMINISTRATOR"})
        void getEmployeeAverageShouldReturn403WhenTheUserIsNotAnOwner(String role) throws Exception {
            // the role changes on each run, so this request replaces the user of @WithMockUser
            mockMvc.perform(get(EMPLOYEE_AVERAGE_URL, RESTAURANT_ID, EMPLOYEE_ID).with(user(OWNER_ID).roles(role)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

            verify(traceHandler, never()).getEmployeeAverage(any(), any());
        }

        @Test
        void getEmployeeAverageShouldReturn503WhenDynamoDbFails() throws Exception {
            when(traceHandler.getEmployeeAverage(RESTAURANT_ID, EMPLOYEE_ID))
                    .thenThrow(new GetTraceException(QUERY_ERROR_MESSAGE, new RuntimeException("aws")));

            getEmployeeAverage(String.valueOf(RESTAURANT_ID), String.valueOf(EMPLOYEE_ID))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.message").value(QUERY_ERROR_MESSAGE));
        }
    }

    // ---------- GET /restaurants/{restaurantId}/employees ----------

    @Nested
    // every test of this endpoint runs as the owner with id OWNER_ID
    @WithMockUser(username = OWNER_ID, roles = OWNER_ROLE)
    class GetEmployeeRankingAverage {

        private ResultActions getEmployeeRanking(String restaurantId) throws Exception {
            return mockMvc.perform(get(EMPLOYEE_RANKING_URL, restaurantId));
        }

        @Test
        void getEmployeeRankingAverageShouldReturn200WithTheEmployeesInTheOrderOfTheHandler() throws Exception {
            when(traceHandler.getEmployeeRankingAverage(RESTAURANT_ID)).thenReturn(List.of(
                    EmployeeAverageResponseDtoTestBuilder.anEmployeeAverageResponse().build(),
                    EmployeeAverageResponseDtoTestBuilder.anEmployeeWithoutAverageResponse().withEmployeeId(8L).build()));

            getEmployeeRanking(String.valueOf(RESTAURANT_ID))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].employeeId").value(EMPLOYEE_ID))
                    .andExpect(jsonPath("$[0].finishedOrders").value(1))
                    .andExpect(jsonPath("$[0].averageDuration.minutes").value(40))
                    .andExpect(jsonPath("$[0].averageDuration.seconds").value(0))
                    .andExpect(jsonPath("$[1].employeeId").value(8))
                    .andExpect(jsonPath("$[1].finishedOrders").value(0))
                    .andExpect(jsonPath("$[1].averageDuration").value(nullValue()));

            verify(traceHandler).getEmployeeRankingAverage(RESTAURANT_ID);
        }

        @Test
        void getEmployeeRankingAverageShouldReturn200WithAnEmptyListWhenThereAreNoEmployees() throws Exception {
            when(traceHandler.getEmployeeRankingAverage(RESTAURANT_ID)).thenReturn(List.of());

            getEmployeeRanking(String.valueOf(RESTAURANT_ID))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "-1"})
        void getEmployeeRankingAverageShouldReturn400WhenTheRestaurantIdIsNotPositive(String restaurantId)
                throws Exception {
            getEmployeeRanking(restaurantId)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(VALIDATION_ERROR_MESSAGE))
                    .andExpect(jsonPath("$.errors.restaurantId").value(RESTAURANT_ID_POSITIVE_MESSAGE));

            verify(traceHandler, never()).getEmployeeRankingAverage(any());
        }

        @Test
        void getEmployeeRankingAverageShouldReturn400WhenTheRestaurantIdIsNotANumber() throws Exception {
            getEmployeeRanking("abc")
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.message").value(INVALID_RESTAURANT_ID_MESSAGE));

            verify(traceHandler, never()).getEmployeeRankingAverage(any());
        }

        @Test
        @WithAnonymousUser
        void getEmployeeRankingAverageShouldReturn401WithoutToken() throws Exception {
            mockMvc.perform(get(EMPLOYEE_RANKING_URL, RESTAURANT_ID))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.message").value(UNAUTHORIZED_MESSAGE));

            verify(traceHandler, never()).getEmployeeRankingAverage(any());
        }

        @ParameterizedTest
        @ValueSource(strings = {"CLIENT", "EMPLOYEE", "ADMINISTRATOR"})
        void getEmployeeRankingAverageShouldReturn403WhenTheUserIsNotAnOwner(String role) throws Exception {
            // the role changes on each run, so this request replaces the user of @WithMockUser
            mockMvc.perform(get(EMPLOYEE_RANKING_URL, RESTAURANT_ID).with(user(OWNER_ID).roles(role)))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403))
                    .andExpect(jsonPath("$.message").value(FORBIDDEN_MESSAGE));

            verify(traceHandler, never()).getEmployeeRankingAverage(any());
        }

        @Test
        void getEmployeeRankingAverageShouldReturn503WhenDynamoDbFails() throws Exception {
            when(traceHandler.getEmployeeRankingAverage(RESTAURANT_ID))
                    .thenThrow(new GetTraceException(QUERY_ERROR_MESSAGE, new RuntimeException("aws")));

            getEmployeeRanking(String.valueOf(RESTAURANT_ID))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.message").value(QUERY_ERROR_MESSAGE));
        }
    }
}

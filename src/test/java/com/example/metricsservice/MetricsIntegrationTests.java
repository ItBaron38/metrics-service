package com.example.metricsservice;

import com.example.metricsservice.dto.AuthRequest;
import com.example.metricsservice.dto.AuthResponse;
import com.example.metricsservice.dto.MetricRequest;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.OffsetDateTime;
import java.util.Map;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class MetricsIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String authToken;
    private String authHeader;

    @BeforeEach
    public void setUp() throws Exception {
        AuthRequest authRequest = new AuthRequest("integration-test-client");
        MvcResult authResult = mockMvc.perform(post("/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(authRequest)))
                .andExpect(status().isOk())
                .andReturn();

        String responseBody = authResult.getResponse().getContentAsString();
        AuthResponse authResponse = objectMapper.readValue(responseBody, AuthResponse.class);
        this.authToken = authResponse.getToken();
        this.authHeader = "Bearer " + this.authToken;
    }

    /**
     * Проверка аутентификации: генерация JWT токена при валидном запросе.
     */
    @Test
    public void testAuthentication() throws Exception {
        AuthRequest authRequest = new AuthRequest("client-auth-test");
        mockMvc.perform(post("/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(authRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").exists());
    }

    /**
     * Проверка безопасности: отказ в доступе без заголовка Authorization (HTTP 401).
     */
    @Test
    public void testUnauthorizedAccessWithoutToken() throws Exception {
        mockMvc.perform(get("/metrics")
                        .param("from", "2026-06-26T00:00:00Z")
                        .param("to", "2026-06-26T23:59:59Z"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Проверка безопасности: отказ в доступе с невалидным токеном (HTTP 401).
     */
    @Test
    public void testUnauthorizedAccessWithInvalidToken() throws Exception {
        mockMvc.perform(get("/metrics")
                        .header("Authorization", "Bearer invalid-token-12345")
                        .param("from", "2026-06-26T00:00:00Z")
                        .param("to", "2026-06-26T23:59:59Z"))
                .andExpect(status().isUnauthorized());
    }

    /**
     * Проверка добавления метрики и последующего получения правильной агрегированной статистики.
     */
    @Test
    public void testSaveAndRetrieveMetrics() throws Exception {
        MetricRequest metricRequest = MetricRequest.builder()
                .timestamp(OffsetDateTime.parse("2026-06-26T14:00:00+03:00"))
                .value(88.0)
                .payload(Map.of("sensor", "pressure-1"))
                .build();

        // 1. Сохранение метрики
        mockMvc.perform(post("/metrics")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(metricRequest)))
                .andExpect(status().isCreated());

        // 2. Запрос статистики в интервале сохранения
        mockMvc.perform(get("/metrics")
                        .header("Authorization", authHeader)
                        .param("from", "2026-06-26T13:59:00+03:00")
                        .param("to", "2026-06-26T14:01:00+03:00"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count", is(1)))
                .andExpect(jsonPath("$.avg", is(88.0)))
                .andExpect(jsonPath("$.min", is(88.0)))
                .andExpect(jsonPath("$.max", is(88.0)));
    }

    /**
     * Проверка запроса статистики в временном диапазоне, где нет метрик (возврат нулей).
     */
    @Test
    public void testRetrieveStatisticsEmptyRange() throws Exception {
        mockMvc.perform(get("/metrics")
                        .header("Authorization", authHeader)
                        .param("from", "2099-01-01T00:00:00Z")
                        .param("to", "2099-01-01T23:59:59Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count", is(0)))
                .andExpect(jsonPath("$.avg", is(0.0)))
                .andExpect(jsonPath("$.min", is(0.0)))
                .andExpect(jsonPath("$.max", is(0.0)));
    }

    /**
     * Проверка JSR-380 валидации: попытка отправить отрицательное значение метрики (HTTP 400).
     */
    @Test
    public void testValidationNegativeMetricValue() throws Exception {
        MetricRequest invalidRequest = MetricRequest.builder()
                .timestamp(OffsetDateTime.now())
                .value(-50.0)
                .payload(Map.of("sensor", "test"))
                .build();

        mockMvc.perform(post("/metrics")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("VALIDATION_FAILED")))
                .andExpect(jsonPath("$.details.value").exists());
    }

    /**
     * Проверка срабатывания Rate Limiting при отправке серии частых запросов.
     */
    @Test
    public void testRateLimiterTrigger() throws Exception {
        AuthRequest authRequest = new AuthRequest("rate-limited-integration-client");
        MvcResult authResult = mockMvc.perform(post("/auth")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(authRequest)))
                .andExpect(status().isOk())
                .andReturn();

        String responseBody = authResult.getResponse().getContentAsString();
        AuthResponse authResponse = objectMapper.readValue(responseBody, AuthResponse.class);
        String tokenHeader = "Bearer " + authResponse.getToken();

        MetricRequest metricRequest = MetricRequest.builder()
                .timestamp(OffsetDateTime.parse("2026-06-26T12:00:00Z"))
                .value(22.4)
                .payload(Map.of("sensor", "temp-2"))
                .build();

        String requestContent = objectMapper.writeValueAsString(metricRequest);

        boolean rateLimited = false;
        for (int i = 0; i < 30; i++) {
            MvcResult result = mockMvc.perform(post("/metrics")
                            .header("Authorization", tokenHeader)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(requestContent))
                    .andReturn();

            int status = result.getResponse().getStatus();
            if (status == 429) {
                rateLimited = true;
                String body = result.getResponse().getContentAsString();
                assertTrue(body.contains("TOO_MANY_REQUESTS"));
                break;
            } else {
                assertEquals(201, status);
            }
        }
        assertTrue(rateLimited, "At least one request out of 30 should be rate limited (429)");
    }

    /**
     * Проверка обработки неверного формата даты в query-параметрах GET-запроса (HTTP 400).
     */
    @Test
    public void testInvalidDateFormatInQueryParameters() throws Exception {
        mockMvc.perform(get("/metrics")
                        .header("Authorization", authHeader)
                        .param("from", "invalid-date-string")
                        .param("to", "2026-06-26T23:59:59Z"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("BAD_REQUEST")));
    }

    /**
     * Проверка обработки неверного формата даты в теле POST-запроса (HTTP 400).
     */
    @Test
    public void testInvalidDateFormatInRequestBody() throws Exception {
        String jsonPayload = "{"
                + "\"timestamp\": \"invalid-date-string\","
                + "\"value\": 50.0,"
                + "\"payload\": {\"sensor\": \"test\"}"
                + "}";

        mockMvc.perform(post("/metrics")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", is("MALFORMED_REQUEST")));
    }
}

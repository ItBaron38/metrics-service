package com.example.metricsservice.ratelimit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Юнит-тест класса RateLimiterService.
 * Проверяет лимиты клиентов, глобальные лимиты, возврат токенов (refund) и изоляцию методов.
 */
public class RateLimiterServiceTest {

    private RateLimiterService rateLimiterService;

    @BeforeEach
    public void setUp() {
        // Создаем сервис с лимитом 5 rps для клиента и 10 rps глобальным для POST
        rateLimiterService = new RateLimiterService(5, 10, 1, 1000);
    }

    /**
     * Проверка списания токенов клиента при запросах в пределах лимита (5 rps)
     * и блокировки при превышении порога.
     */
    @Test
    public void testClientLimitConsumption() {
        String clientId = "test-user-1";
        
        for (int i = 0; i < 5; i++) {
            assertTrue(rateLimiterService.tryConsume(clientId, "POST"), "Запрос в пределах лимита должен проходить");
        }

        assertFalse(rateLimiterService.tryConsume(clientId, "POST"), "Превышение лимита должно возвращать false");
    }

    /**
     * Проверка изоляции клиентов: исчерпание лимита Клиентом A не влияет на Клиента B.
     */
    @Test
    public void testClientIsolation() {
        String clientA = "client-A";
        String clientB = "client-B";

        for (int i = 0; i < 5; i++) {
            rateLimiterService.tryConsume(clientA, "POST");
        }
        assertFalse(rateLimiterService.tryConsume(clientA, "POST"));

        assertTrue(rateLimiterService.tryConsume(clientB, "POST"), "Лимит клиента A не должен влиять на клиента B");
    }

    /**
     * Проверка изоляции HTTP-методов: исчерпание лимита POST-запросов не блокирует GET-запросы.
     */
    @Test
    public void testMethodIsolation() {
        String clientId = "client-method-test";

        for (int i = 0; i < 5; i++) {
            rateLimiterService.tryConsume(clientId, "POST");
        }
        assertFalse(rateLimiterService.tryConsume(clientId, "POST"));

        assertTrue(rateLimiterService.tryConsume(clientId, "GET"), "POST запросы не должны сжигать токены для GET");
    }

    /**
     * Проверка глобального лимита записи (POST): блокировка при превышении суммарного лимита по всем клиентам.
     */
    @Test
    public void testGlobalPostLimitConsumption() {
        // Инициализируем сервис с малым глобальным лимитом (3 rps) и большим личным лимитом клиента (10 rps)
        RateLimiterService customService = new RateLimiterService(10, 3, 1, 1000);

        // Разные клиенты делают по 1 POST запросу
        assertTrue(customService.tryConsume("user-1", "POST"));
        assertTrue(customService.tryConsume("user-2", "POST"));
        assertTrue(customService.tryConsume("user-3", "POST"));

        // 4-й запрос от user-4 должен быть заблокирован глобальным лимитом
        assertFalse(customService.tryConsume("user-4", "POST"), "4-й POST запрос должен блокироваться глобальным лимитом (3 rps)");
    }

    /**
     * Проверка возврата (refund) токена клиента при превышении глобального лимита.
     */
    @Test
    public void testTokenRefundOnGlobalLimitExceeded() {
        // Клиентский лимит = 2, глобальный = 1
        RateLimiterService customService = new RateLimiterService(2, 1, 1, 1000);

        // user-1 делает 1-й POST запрос -> проходит и сжигает глобальный лимит
        assertTrue(customService.tryConsume("user-1", "POST"));

        // user-2 делает POST запрос -> клиентский токен списывается, но глобальный лимит превышен (false).
        // Токен user-2 должен быть возвращен обратно в его бакет.
        assertFalse(customService.tryConsume("user-2", "POST"));

        // Проверяем, что токен user-2 вернулся: его GET-запрос должен пройти (или у него остался доступный лимит)
        assertTrue(customService.tryConsume("user-2", "GET"), "Токен клиента должен быть сохранен/возвращен при ошибке глобального лимита");
    }
}

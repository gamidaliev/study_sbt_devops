package ru.study.devops;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthServiceTest {
    @Test
    void healthReturnsOk() {
        var response = HealthService.route("GET", "/health");
        assertEquals(200, response.status());
        assertEquals("OK", response.body());
    }

    @Test
    void unknownPathReturnsNotFound() {
        assertEquals(404, HealthService.route("GET", "/health/unknown").status());
    }

    @Test
    void healthRejectsPost() {
        assertEquals(405, HealthService.route("POST", "/health").status());
    }
}

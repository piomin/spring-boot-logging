package com.github.piomin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import ch.qos.logback.classic.spi.ILoggingEvent;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
class RequestIdPropagationTests extends AbstractLoggingTests {

    @Test
    void shouldEchoProvidedIdsInResponseHeadersAndMdc() {
        restTestClient.get().uri("/test/{id}", 1)
                .header("X-Request-ID", "req-1")
                .header("X-Correlation-ID", "corr-1")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Request-ID", "req-1")
                .expectHeader().valueEquals("X-Correlation-ID", "corr-1");

        assertEquals(2, memoryAppender.waitForSize(2));
        memoryAppender.getLoggedEvents().forEach(event -> {
            assertEquals("req-1", event.getMDCPropertyMap().get("X-Request-ID"));
            assertEquals("corr-1", event.getMDCPropertyMap().get("X-Correlation-ID"));
        });
    }

    @Test
    void shouldGenerateIdsWhenNotProvided() {
        var headers = restTestClient.get().uri("/test/{id}", 1)
                .exchange()
                .expectStatus().isOk()
                .returnResult().getResponseHeaders();

        String requestId = headers.getFirst("X-Request-ID");
        String correlationId = headers.getFirst("X-Correlation-ID");
        assertNotNull(requestId);
        assertNotNull(correlationId);
        assertEquals(36, requestId.length());
        assertEquals(36, correlationId.length());
        assertNotEquals(requestId, correlationId);
    }

    @Test
    void shouldNotLogHeadersByDefault() {
        restTestClient.get().uri("/test/{id}", 1).header("X-Custom", "abc").exchange().expectStatus().isOk();

        assertTrue(memoryAppender.search("headers=").isEmpty());
    }

    @Test
    void shouldLogResponseWithStatus500WhenControllerFails() {
        restTestClient.get().uri("/test/error")
                .exchange()
                .expectStatus().is5xxServerError();

        assertEquals(2, memoryAppender.waitForSize(2));
        assertFalse(memoryAppender.search("Request:").isEmpty());
        assertFalse(memoryAppender.search("status=500").isEmpty());
    }
}

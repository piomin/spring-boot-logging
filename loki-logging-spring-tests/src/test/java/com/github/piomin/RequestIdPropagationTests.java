package com.github.piomin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import ch.qos.logback.classic.spi.ILoggingEvent;
import com.github.loki4j.slf4j.marker.AbstractKeyValueMarker;
import org.slf4j.MDC;

import java.util.List;
import java.util.Map;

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

    @Test
    void shouldAttachLabelMarkersToRequestAndResponseLogs() {
        String requestId = restTestClient.get().uri("/test/{id}", 1)
                .header("X-Request-ID", "req-label")
                .header("X-Correlation-ID", "corr-label")
                .exchange()
                .expectStatus().isOk()
                .returnResult().getResponseHeaders().getFirst("X-Request-ID");
        assertEquals("req-label", requestId);

        List<ILoggingEvent> events = memoryAppender.getLoggedEvents();
        assertEquals(2, events.size());
        // label values are resolved lazily from the MDC of the logging thread, so restore it from the event
        try {
            Map<String, Map<String, String>> labels = new java.util.LinkedHashMap<>();
            for (ILoggingEvent event : events) {
                MDC.setContextMap(event.getMDCPropertyMap());
                labels.put(event.getFormattedMessage().substring(0, 7),
                        ((AbstractKeyValueMarker) event.getMarkerList().get(0)).getKeyValuePairs());
            }
            labels.values().forEach(l -> {
                assertEquals("true", l.get("audit"));
                assertEquals("req-label", l.get("requestId"));
                assertEquals("corr-label", l.get("correlationId"));
            });
            Map<String, String> response = labels.get("Respons");
            assertEquals("200", response.get("responseStatus"));
            assertNotNull(response.get("responseTime"));
        } finally {
            MDC.clear();
        }
    }
}

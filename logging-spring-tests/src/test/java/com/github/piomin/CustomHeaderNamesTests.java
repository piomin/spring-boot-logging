package com.github.piomin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"logging.logstash.request-id-header-name=X-My-Request",
                "logging.logstash.correlation-id-header-name=X-My-Correlation"})
@AutoConfigureRestTestClient
class CustomHeaderNamesTests extends AbstractLoggingTests {

    @Test
    void shouldUseConfiguredHeaderNamesForRequestAndResponse() {
        var headers = restTestClient.get().uri("/test/{id}", 1)
                .header("X-My-Request", "my-req")
                .header("X-My-Correlation", "my-corr")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-My-Request", "my-req")
                .expectHeader().valueEquals("X-My-Correlation", "my-corr")
                .returnResult().getResponseHeaders();

        assertNull(headers.getFirst("X-Request-ID"));
        assertNull(headers.getFirst("X-Correlation-ID"));
        memoryAppender.getLoggedEvents().forEach(event -> {
            assertEquals("my-req", event.getMDCPropertyMap().get("X-My-Request"));
            assertEquals("my-corr", event.getMDCPropertyMap().get("X-My-Correlation"));
        });
    }

    @Test
    void shouldGenerateIdsUnderConfiguredNames() {
        var headers = restTestClient.get().uri("/test/{id}", 1)
                .exchange()
                .expectStatus().isOk()
                .returnResult().getResponseHeaders();

        assertEquals(36, headers.getFirst("X-My-Request").length());
        assertEquals(36, headers.getFirst("X-My-Correlation").length());
    }
}

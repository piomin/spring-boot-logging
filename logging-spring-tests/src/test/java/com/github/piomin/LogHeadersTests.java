package com.github.piomin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "logging.logstash.log-headers=true")
@AutoConfigureRestTestClient
class LogHeadersTests extends AbstractLoggingTests {

    @Test
    void shouldLogRequestAndResponseHeaders() {
        restTestClient.get().uri("/test/{id}", 1)
                .header("X-Custom", "abc")
                .exchange()
                .expectStatus().isOk();

        assertEquals(2, memoryAppender.waitForSize(2));
        assertFalse(memoryAppender.search("Request:").isEmpty());
        assertTrue(memoryAppender.search("Request:").get(0).getFormattedMessage().contains("headers="));
        assertTrue(memoryAppender.search("Request:").get(0).getFormattedMessage().contains("X-Custom"));
        assertTrue(memoryAppender.search("Response(").get(0).getFormattedMessage().contains("headers="));
        assertTrue(memoryAppender.search("Response(").get(0).getFormattedMessage().contains("X-Request-ID"));
    }
}

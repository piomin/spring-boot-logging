package com.github.piomin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "logging.logstash.ignore-patterns=/test/1")
@AutoConfigureRestTestClient
class IgnorePatternsTests extends AbstractLoggingTests {

    @Test
    void shouldNotLogRequestMatchingIgnorePattern() {
        var headers = restTestClient.get().uri("/test/{id}", 1)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("Hello-1")
                .returnResult().getResponseHeaders();

        assertEquals(0, memoryAppender.getSize());
        assertNull(headers.getFirst("X-Request-ID"));
    }

    @Test
    void shouldStillLogOtherRequests() {
        restTestClient.get().uri("/test/{id}", 2)
                .exchange()
                .expectStatus().isOk();

        assertEquals(2, memoryAppender.waitForSize(2));
    }
}

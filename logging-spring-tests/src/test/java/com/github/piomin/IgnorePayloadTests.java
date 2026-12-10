package com.github.piomin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "logging.logstash.ignore-payload=true")
@AutoConfigureRestTestClient
class IgnorePayloadTests extends AbstractLoggingTests {

    @Test
    void shouldNotLogRequestAndResponsePayload() {
        restTestClient.post().uri("/test").body(1)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("Hello-1");

        assertEquals(2, memoryAppender.waitForSize(2));
        assertTrue(memoryAppender.search("payload").isEmpty());
        assertFalse(memoryAppender.search("method=POST, uri=/test").isEmpty());
        assertFalse(memoryAppender.search("status=200").isEmpty());
    }
}

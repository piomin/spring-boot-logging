package com.github.piomin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "logging.logstash.log-headers=true")
@AutoConfigureWebTestClient
class ReactiveLogHeadersTests extends AbstractReactiveLoggingTests {

    @Test
    void shouldLogRequestAndResponseHeaders() {
        webTestClient.get().uri("/test/{id}", 1)
                .header("X-Custom", "abc")
                .exchange()
                .expectStatus().isOk();

        assertEquals(2, memoryAppender.waitForSize(2));
        assertTrue(memoryAppender.search("Request:").get(0).getFormattedMessage().contains("X-Custom"));
        assertTrue(memoryAppender.search("Response(").get(0).getFormattedMessage().contains("headers="));
    }
}

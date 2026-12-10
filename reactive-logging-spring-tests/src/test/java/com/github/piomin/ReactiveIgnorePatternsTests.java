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
        properties = "logging.logstash.ignore-patterns=/test/1")
@AutoConfigureWebTestClient
class ReactiveIgnorePatternsTests extends AbstractReactiveLoggingTests {

    @Test
    void shouldNotLogRequestMatchingIgnorePattern() {
        var headers = webTestClient.get().uri("/test/{id}", 1)
                .exchange()
                .expectStatus().isOk()
                .returnResult(String.class).getResponseHeaders();

        assertEquals(0, memoryAppender.getSize());
        assertNull(headers.getFirst("X-Request-ID"));
    }

    @Test
    void shouldStillLogOtherRequests() {
        webTestClient.get().uri("/test/{id}", 2).exchange().expectStatus().isOk();

        assertEquals(2, memoryAppender.waitForSize(2));
    }
}

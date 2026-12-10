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
        properties = "logging.logstash.use-content-length=false")
@AutoConfigureWebTestClient
class ReactiveContentLengthTests extends AbstractReactiveLoggingTests {

    @Test
    void shouldNotLogBodylessRequestInFilterWhenContentLengthIsNotUsed() {
        webTestClient.get().uri("/test/{id}", 1).exchange().expectStatus().isOk();

        assertTrue(memoryAppender.search("Request:").isEmpty());
        assertTrue(memoryAppender.search("Response(").stream()
                .noneMatch(e -> e.getLoggerName().endsWith("ReactiveSpringLoggingFilter")));
    }

    @Test
    void shouldStillLogBodyThroughInterceptors() {
        webTestClient.post().uri("/test").bodyValue(1).exchange().expectStatus().isOk();

        assertFalse(memoryAppender.search("payload=1").isEmpty());
    }
}

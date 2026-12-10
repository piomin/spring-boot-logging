package com.github.piomin;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
class ReactiveBehaviourTests extends AbstractReactiveLoggingTests {

    @Test
    void shouldEchoProvidedRequestId() {
        webTestClient.get().uri("/test/{id}", 1)
                .header("X-Request-ID", "req-1")
                .exchange()
                .expectStatus().isOk()
                .expectHeader().valueEquals("X-Request-ID", "req-1");

        assertFalse(memoryAppender.search("id=req-1").isEmpty());
    }

    @Test
    void shouldGenerateRequestIdWhenNotProvided() {
        String requestId = webTestClient.get().uri("/test/{id}", 1)
                .exchange()
                .expectStatus().isOk()
                .returnResult(String.class).getResponseHeaders().getFirst("X-Request-ID");

        assertNotNull(requestId);
        assertEquals(36, requestId.length());
    }

    @Test
    void shouldNotLogHeadersByDefault() {
        webTestClient.get().uri("/test/{id}", 1).header("X-Custom", "abc").exchange().expectStatus().isOk();

        assertTrue(memoryAppender.search("headers=").isEmpty());
    }

    @Test
    void shouldLogResponseWithStatus500WhenControllerFails() {
        webTestClient.get().uri("/test/error")
                .exchange()
                .expectStatus().is5xxServerError();

        memoryAppender.waitForSize(2);
        assertFalse(memoryAppender.search("Request:").isEmpty());
        assertFalse(memoryAppender.search("status=500").isEmpty());
    }

    @Test
    void shouldLogEveryFormFieldOfUrlencodedRequest() {
        MultiValueMap<String, String> formData = new LinkedMultiValueMap<>();
        formData.add("id", "1");
        formData.add("name", "test");

        webTestClient.post().uri("/test/req-param")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(BodyInserters.fromFormData(formData))
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("Hello-1");

        assertEquals(2, memoryAppender.waitForSize(2));
        assertFalse(memoryAppender.search("id=1").isEmpty());
        assertFalse(memoryAppender.search("name=test").isEmpty());
    }

    @Test
    void shouldLogEmptyFormAsRequestWithoutPayload() {
        webTestClient.post().uri("/test/req-param")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .bodyValue("")
                .exchange()
                .expectStatus().isOk();

        assertEquals(1, memoryAppender.search("Request:").size());
        assertTrue(memoryAppender.search("Request:").get(0).getFormattedMessage().contains("payload={}"));
    }

    @Test
    void shouldLogEveryChunkOfStreamedResponse() {
        webTestClient.get().uri("/test/chunks")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("abc");

        memoryAppender.waitForSize(4);
        assertFalse(memoryAppender.search("payload=a").isEmpty());
        assertFalse(memoryAppender.search("payload=b").isEmpty());
        assertFalse(memoryAppender.search("payload=c").isEmpty());
    }
}

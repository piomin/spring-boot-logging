package pl.piomin.logging.reactive.interceptor;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.http.server.reactive.MockServerHttpResponse;
import pl.piomin.logging.reactive.LogCapture;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoggingInterceptorsTest {

    private final DefaultDataBufferFactory bufferFactory = DefaultDataBufferFactory.sharedInstance;
    private LogCapture requestLogs;
    private LogCapture responseLogs;

    @BeforeEach
    void setup() {
        requestLogs = new LogCapture(RequestLoggingInterceptor.class);
        responseLogs = new LogCapture(ResponseLoggingInterceptor.class);
    }

    @AfterEach
    void cleanup() {
        requestLogs.close();
        responseLogs.close();
    }

    private DataBuffer buffer(String value) {
        return bufferFactory.wrap(value.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    void shouldLogRequestBody() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/test").body("1");

        new RequestLoggingInterceptor(request, false, "req-1").getBody().blockLast();

        assertEquals(1, requestLogs.messages().size());
        assertEquals("Request: id=req-1, method=POST, uri=/test, payload=1, audit=true", requestLogs.messages().get(0));
    }

    @Test
    void shouldLogRequestHeadersWhenEnabled() {
        MockServerHttpRequest request = MockServerHttpRequest.post("/test").header("X-Test", "abc").body("1");

        new RequestLoggingInterceptor(request, true, "req-1").getBody().blockLast();

        assertTrue(requestLogs.messages().get(0).contains("headers="));
        assertTrue(requestLogs.messages().get(0).contains("X-Test"));
        assertTrue(requestLogs.messages().get(0).contains("payload=1"));
    }

    @Test
    void shouldNotLogAnythingForRequestWithoutBody() {
        new RequestLoggingInterceptor(MockServerHttpRequest.get("/test").build(), false, "req-1").getBody().blockLast();

        assertEquals(0, requestLogs.messages().size());
    }

    @Test
    void shouldLogResponseBody() {
        MockServerHttpResponse response = new MockServerHttpResponse();
        response.setStatusCode(HttpStatus.OK);

        new ResponseLoggingInterceptor(response, System.currentTimeMillis(), false, "req-1")
                .writeWith(Flux.just(buffer("Hello-1"))).block();

        assertEquals("Hello-1", response.getBodyAsString().block());
        assertEquals(1, responseLogs.messages().size());
        assertTrue(responseLogs.messages().get(0).contains("id=req-1, status=200, payload=Hello-1"));
    }

    @Test
    void shouldLogResponseHeadersWhenEnabled() {
        MockServerHttpResponse response = new MockServerHttpResponse();
        response.setStatusCode(HttpStatus.OK);
        response.getHeaders().add("X-Test", "abc");

        new ResponseLoggingInterceptor(response, System.currentTimeMillis(), true, "req-1")
                .writeWith(Flux.just(buffer("Hello-1"))).block();

        assertTrue(responseLogs.messages().get(0).contains("headers="));
        assertTrue(responseLogs.messages().get(0).contains("X-Test"));
    }

    @Test
    void shouldNotLoseAnyChunkOfMultiBufferResponse() {
        MockServerHttpResponse response = new MockServerHttpResponse();
        response.setStatusCode(HttpStatus.OK);

        new ResponseLoggingInterceptor(response, System.currentTimeMillis(), false, "req-1")
                .writeWith(Flux.just(buffer("a"), buffer("b"), buffer("c"))).block();

        assertEquals("abc", response.getBodyAsString().block());
        assertEquals(3, responseLogs.messages().size());
        assertTrue(responseLogs.messages().get(0).contains("payload=a"));
        assertTrue(responseLogs.messages().get(1).contains("payload=b"));
        assertTrue(responseLogs.messages().get(2).contains("payload=c"));
    }
}

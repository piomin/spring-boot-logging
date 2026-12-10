package pl.piomin.logging.reactive.filter;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.WebFilterChain;
import pl.piomin.logging.reactive.LogCapture;
import pl.piomin.logging.reactive.util.UniqueIDGenerator;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReactiveSpringLoggingFilterTest {

    private static final WebFilterChain EMPTY_CHAIN = exchange -> Mono.empty();

    private LogCapture logs;

    @BeforeEach
    void setup() {
        logs = new LogCapture(ReactiveSpringLoggingFilter.class);
    }

    @AfterEach
    void cleanup() {
        logs.close();
    }

    private ReactiveSpringLoggingFilter filter(String ignorePatterns, boolean logHeaders, boolean useContentLength) {
        return new ReactiveSpringLoggingFilter(new UniqueIDGenerator("X-Request-ID", "X-Correlation-ID"),
                ignorePatterns, logHeaders, useContentLength, "X-Request-ID");
    }

    private MockServerWebExchange exchange(String path, String requestId) {
        MockServerHttpRequest.BaseBuilder<?> request = MockServerHttpRequest.get(path);
        if (requestId != null) {
            request.header("X-Request-ID", requestId);
        }
        MockServerWebExchange exchange = MockServerWebExchange.from(request);
        exchange.getResponse().setStatusCode(HttpStatus.OK);
        return exchange;
    }

    @Test
    void shouldReturnRequestIdFromRequestInResponseHeader() {
        MockServerWebExchange exchange = exchange("/test/1", "req-1");

        filter(null, false, true).filter(exchange, EMPTY_CHAIN).block();

        assertEquals("req-1", exchange.getResponse().getHeaders().getFirst("X-Request-ID"));
    }

    @Test
    void shouldGenerateRequestIdWhenMissing() {
        MockServerWebExchange exchange = exchange("/test/1", null);

        filter(null, false, true).filter(exchange, EMPTY_CHAIN).block();

        assertEquals(36, exchange.getResponse().getHeaders().getFirst("X-Request-ID").length());
    }

    @Test
    void shouldKeepRequestIdsSeparateForOverlappingRequests() {
        ReactiveSpringLoggingFilter filter = filter(null, false, true);
        MockServerWebExchange first = exchange("/test/1", "req-A");
        MockServerWebExchange second = exchange("/test/2", "req-B");

        // the second request starts before the first one completes
        Mono<Void> firstResult = filter.filter(first, EMPTY_CHAIN);
        filter.filter(second, EMPTY_CHAIN).block();
        firstResult.block();

        assertEquals("req-A", first.getResponse().getHeaders().getFirst("X-Request-ID"));
        assertEquals("req-B", second.getResponse().getHeaders().getFirst("X-Request-ID"));
        assertEquals(1, logs.messages().stream().filter(m -> m.startsWith("Response") && m.contains("id=req-A")).count());
        assertEquals(1, logs.messages().stream().filter(m -> m.startsWith("Response") && m.contains("id=req-B")).count());
    }

    @Test
    void shouldLogRequestAndResponseWhenNoContentLength() {
        filter(null, false, true).filter(exchange("/test/1", "req-1"), EMPTY_CHAIN).block();

        assertEquals(2, logs.messages().size());
        assertTrue(logs.messages().get(0).startsWith("Request: id=req-1, method=GET, uri=/test/1"));
        assertTrue(logs.messages().get(1).startsWith("Response("));
        assertTrue(logs.messages().get(1).contains("id=req-1, status=200"));
    }

    @Test
    void shouldLogHeadersWhenEnabled() {
        filter(null, true, true).filter(exchange("/test/1", "req-1"), EMPTY_CHAIN).block();

        assertTrue(logs.messages().get(0).contains("headers="));
        assertTrue(logs.messages().get(0).contains("X-Request-ID"));
        assertTrue(logs.messages().get(1).contains("headers="));
    }

    @Test
    void shouldNotLogHeadersByDefault() {
        filter(null, false, true).filter(exchange("/test/1", "req-1"), EMPTY_CHAIN).block();

        logs.messages().forEach(m -> assertTrue(!m.contains("headers="), m));
    }

    @Test
    void shouldNotLogWhenContentLengthIsNotUsed() {
        filter(null, false, false).filter(exchange("/test/1", "req-1"), EMPTY_CHAIN).block();

        assertEquals(0, logs.messages().size());
    }

    @Test
    void shouldNotLogRequestWithBodyInFilter() {
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.post("/test").header("Content-Length", "5").body("hello"));
        exchange.getResponse().setStatusCode(HttpStatus.OK);
        exchange.getResponse().getHeaders().setContentLength(7);

        filter(null, false, true).filter(exchange, EMPTY_CHAIN).block();

        assertEquals(0, logs.messages().size());
    }

    @Test
    void shouldSkipIgnoredPaths() {
        MockServerWebExchange exchange = exchange("/actuator/health", "req-1");
        AtomicInteger calls = new AtomicInteger();

        filter("/actuator/.*", false, true).filter(exchange, e -> {
            calls.incrementAndGet();
            return Mono.empty();
        }).block();

        assertEquals(1, calls.get());
        assertEquals(0, logs.messages().size());
        assertEquals(null, exchange.getResponse().getHeaders().getFirst("X-Request-ID"));
    }

    @Test
    void shouldLogResponseWith500AndPropagateErrorFromChain() {
        MockServerWebExchange exchange = exchange("/test/error", "req-1");

        assertThrows(IllegalStateException.class, () ->
                filter(null, false, true).filter(exchange, e -> Mono.error(new IllegalStateException("boom"))).block());

        assertTrue(logs.messages().stream().anyMatch(m -> m.startsWith("Response(") && m.contains("status=500")),
                logs.messages().toString());
    }
}

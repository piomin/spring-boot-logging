package pl.piomin.logging.commons.client;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;

import java.io.IOException;
import java.net.URI;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class SetHeaderInterceptorsTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    private HttpRequest call(ClientHttpRequestInterceptor interceptor) throws IOException {
        MockClientHttpRequest request = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://localhost/test"));
        MockClientHttpResponse response = new MockClientHttpResponse(new byte[0], 200);
        ClientHttpResponse result = interceptor.intercept(request, new byte[0], (req, body) -> response);
        assertSame(response, result);
        return request;
    }

    @Test
    void restClientInterceptorShouldPropagateIdsFromMdc() throws IOException {
        MDC.put("X-Request-ID", "req-1");
        MDC.put("X-Correlation-ID", "corr-1");

        HttpRequest request = call(new RestClientSetHeaderInterceptor());

        assertEquals(List.of("req-1"), request.getHeaders().get("X-Request-ID"));
        assertEquals(List.of("corr-1"), request.getHeaders().get("X-Correlation-ID"));
    }

    @Test
    void restClientInterceptorShouldSkipMissingIds() throws IOException {
        HttpRequest request = call(new RestClientSetHeaderInterceptor());

        assertFalse(request.getHeaders().containsHeader("X-Request-ID"));
        assertFalse(request.getHeaders().containsHeader("X-Correlation-ID"));
    }

    @Test
    void restTemplateInterceptorShouldPropagateIdsFromMdc() throws IOException {
        MDC.put("X-Request-ID", "req-2");
        MDC.put("X-Correlation-ID", "corr-2");

        HttpRequest request = call(new RestTemplateSetHeaderInterceptor());

        assertEquals(List.of("req-2"), request.getHeaders().get("X-Request-ID"));
        assertEquals(List.of("corr-2"), request.getHeaders().get("X-Correlation-ID"));
    }

    @Test
    void restTemplateInterceptorShouldSkipMissingIds() throws IOException {
        HttpRequest request = call(new RestTemplateSetHeaderInterceptor());

        assertNull(request.getHeaders().getFirst("X-Request-ID"));
        assertFalse(request.getHeaders().containsHeader("X-Request-ID"));
        assertFalse(request.getHeaders().containsHeader("X-Correlation-ID"));
    }
}

package pl.piomin.logging.commons.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class UniqueIDGeneratorTest {

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void shouldUseIdsFromRequestHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Request-ID", "req-1");
        request.addHeader("X-Correlation-ID", "corr-1");

        new UniqueIDGenerator("X-Request-ID", "X-Correlation-ID").generateAndSetMDC(request);

        assertEquals("req-1", MDC.get("X-Request-ID"));
        assertEquals("corr-1", MDC.get("X-Correlation-ID"));
    }

    @Test
    void shouldGenerateUuidsWhenHeadersMissing() {
        new UniqueIDGenerator("X-Request-ID", "X-Correlation-ID").generateAndSetMDC(new MockHttpServletRequest());

        assertEquals(36, UUID.fromString(MDC.get("X-Request-ID")).toString().length());
        assertEquals(36, UUID.fromString(MDC.get("X-Correlation-ID")).toString().length());
        assertNotEquals(MDC.get("X-Request-ID"), MDC.get("X-Correlation-ID"));
    }

    @Test
    void shouldUseConfiguredHeaderNames() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("X-Custom-Request", "req-2");

        new UniqueIDGenerator("X-Custom-Request", "X-Custom-Correlation").generateAndSetMDC(request);

        assertEquals("req-2", MDC.get("X-Custom-Request"));
        assertNull(MDC.get("X-Request-ID"));
        assertEquals(36, MDC.get("X-Custom-Correlation").length());
    }
}

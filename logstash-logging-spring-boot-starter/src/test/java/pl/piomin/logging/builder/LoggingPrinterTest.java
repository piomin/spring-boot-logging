package pl.piomin.logging.builder;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import pl.piomin.logging.commons.wrapper.SpringRequestWrapper;
import pl.piomin.logging.commons.wrapper.SpringResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LoggingPrinterTest {

    private Logger logger;
    private ListAppender<ILoggingEvent> appender;

    @BeforeEach
    void setup() {
        logger = (Logger) LoggerFactory.getLogger(LoggingPrinterTest.class);
        logger.setLevel(Level.INFO);
        appender = new ListAppender<>();
        appender.setContext(logger.getLoggerContext());
        appender.start();
        logger.addAppender(appender);
    }

    @AfterEach
    void cleanup() {
        logger.detachAppender(appender);
        appender.stop();
    }

    private SpringRequestWrapper request() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/test");
        request.setCharacterEncoding("UTF-8");
        request.addHeader("X-Request-ID", "req-1");
        request.setContent("secret-body".getBytes(StandardCharsets.UTF_8));
        return new SpringRequestWrapper(request);
    }

    private SpringResponseWrapper response() throws IOException {
        SpringResponseWrapper response = new SpringResponseWrapper(new MockHttpServletResponse());
        response.setHeader("X-Request-ID", "req-1");
        response.getOutputStream().write("secret-response".getBytes(StandardCharsets.UTF_8));
        return response;
    }

    private String lastMessage() {
        assertEquals(1, appender.list.size());
        return appender.list.get(0).getFormattedMessage();
    }

    private LoggingPrinter printer(boolean logHeaders, boolean ignorePayload) {
        return new LoggingPrinter.Builder().showLogHeader(logHeaders).ignorePayload(ignorePayload).build(logger);
    }

    @Test
    void shouldPrintRequestWithPayloadOnly() throws IOException {
        printer(false, false).printRequest(request());

        String message = lastMessage();
        assertEquals("Request: method=POST, uri=/test, payload=secret-body, audit=true", message);
    }

    @Test
    void shouldPrintRequestWithPayloadAndHeaders() throws IOException {
        printer(true, false).printRequest(request());

        String message = lastMessage();
        assertTrue(message.contains("payload=secret-body"));
        assertTrue(message.contains("headers={X-Request-ID=req-1}"));
    }

    @Test
    void shouldPrintRequestWithoutPayloadWhenIgnored() throws IOException {
        printer(false, true).printRequest(request());

        String message = lastMessage();
        assertEquals("Request: method=POST, uri=/test, audit=true", message);
        assertFalse(message.contains("secret-body"));
    }

    @Test
    void shouldPrintRequestWithHeadersButWithoutPayloadWhenIgnored() throws IOException {
        printer(true, true).printRequest(request());

        String message = lastMessage();
        assertTrue(message.contains("headers={X-Request-ID=req-1}"));
        assertFalse(message.contains("payload"));
        assertFalse(message.contains("secret-body"));
    }

    @Test
    void shouldPrintResponseWithPayloadOnly() throws IOException {
        printer(false, false).printResponse(response(), 12, 200);

        assertEquals("Response(12 ms): status=200, payload=secret-response, audit=true", lastMessage());
    }

    @Test
    void shouldPrintResponseWithPayloadAndHeaders() throws IOException {
        printer(true, false).printResponse(response(), 12, 200);

        String message = lastMessage();
        assertTrue(message.contains("payload=secret-response"));
        assertTrue(message.contains("headers={X-Request-ID=req-1}"));
    }

    @Test
    void shouldPrintResponseWithoutPayloadWhenIgnored() throws IOException {
        printer(false, true).printResponse(response(), 12, 200);

        String message = lastMessage();
        assertEquals("Response(12 ms): status=200, audit=true", message);
        assertFalse(message.contains("secret-response"));
    }

    @Test
    void shouldPrintResponseWithHeadersButWithoutPayloadWhenIgnored() throws IOException {
        printer(true, true).printResponse(response(), 12, 500);

        String message = lastMessage();
        assertTrue(message.contains("status=500"));
        assertTrue(message.contains("headers={X-Request-ID=req-1}"));
        assertFalse(message.contains("payload"));
    }
}

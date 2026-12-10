package pl.piomin.logging.commons.wrapper;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletResponse;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SpringResponseWrapperTest {

    @Test
    void shouldCopyBytesWrittenToOutputStream() throws IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();
        SpringResponseWrapper wrapper = new SpringResponseWrapper(response);

        wrapper.getOutputStream().write("Hello-1".getBytes(StandardCharsets.UTF_8));
        wrapper.flushBuffer();

        assertEquals("Hello-1", new String(wrapper.getContentAsByteArray(), StandardCharsets.UTF_8));
        assertEquals("Hello-1", response.getContentAsString());
    }

    @Test
    void shouldCopyTextWrittenToWriter() throws IOException {
        MockHttpServletResponse response = new MockHttpServletResponse();
        SpringResponseWrapper wrapper = new SpringResponseWrapper(response);

        wrapper.getWriter().write("Hello-2");

        assertEquals("Hello-2", new String(wrapper.getContentAsByteArray(), StandardCharsets.UTF_8));
        assertEquals("Hello-2", response.getContentAsString());
    }

    @Test
    void shouldReturnEmptyContentWhenNothingWritten() throws IOException {
        SpringResponseWrapper wrapper = new SpringResponseWrapper(new MockHttpServletResponse());

        assertArrayEquals(new byte[0], wrapper.getContentAsByteArray());
    }

    @Test
    void shouldNotAllowWriterAfterOutputStream() throws IOException {
        SpringResponseWrapper wrapper = new SpringResponseWrapper(new MockHttpServletResponse());
        wrapper.getOutputStream();

        assertThrows(IllegalStateException.class, wrapper::getWriter);
    }

    @Test
    void shouldNotAllowOutputStreamAfterWriter() throws IOException {
        SpringResponseWrapper wrapper = new SpringResponseWrapper(new MockHttpServletResponse());
        wrapper.getWriter();

        assertThrows(IllegalStateException.class, wrapper::getOutputStream);
    }

    @Test
    void shouldReturnAllHeaders() throws IOException {
        SpringResponseWrapper wrapper = new SpringResponseWrapper(new MockHttpServletResponse());
        wrapper.setHeader("X-Request-ID", "req-1");

        assertEquals("req-1", wrapper.getAllHeaders().get("X-Request-ID"));
    }
}

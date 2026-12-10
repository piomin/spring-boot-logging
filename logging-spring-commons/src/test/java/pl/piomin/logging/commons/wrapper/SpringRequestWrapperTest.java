package pl.piomin.logging.commons.wrapper;

import org.apache.commons.io.IOUtils;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SpringRequestWrapperTest {

    @Test
    void shouldReadBodyMoreThanOnce() throws IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/test");
        request.setContent("1".getBytes(StandardCharsets.UTF_8));

        SpringRequestWrapper wrapper = new SpringRequestWrapper(request);

        assertEquals("1", IOUtils.toString(wrapper.getInputStream(), StandardCharsets.UTF_8));
        assertEquals("1", IOUtils.toString(wrapper.getInputStream(), StandardCharsets.UTF_8));
    }

    @Test
    void shouldUseQueryStringAsBodyWhenPresent() throws IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/test/req-param");
        request.setQueryString("id=1");

        SpringRequestWrapper wrapper = new SpringRequestWrapper(request);

        assertEquals("id=1", IOUtils.toString(wrapper.getInputStream(), StandardCharsets.UTF_8));
    }

    @Test
    void shouldNotReadMultipartBody() throws IOException {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/test/req-file");
        request.setContentType("multipart/form-data; boundary=xyz");
        request.setContent("--xyz\r\nbinary\r\n--xyz--".getBytes(StandardCharsets.UTF_8));

        SpringRequestWrapper wrapper = new SpringRequestWrapper(request);

        assertArrayEquals(new byte[0], IOUtils.toByteArray(wrapper.getInputStream()));
    }

    @Test
    void shouldKeepRequestParameters() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/test");
        request.setParameter("id", "1");

        SpringRequestWrapper wrapper = new SpringRequestWrapper(request);

        assertEquals("1", wrapper.getParameterMap().get("id")[0]);
    }

    @Test
    void shouldReturnAllHeaders() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/test");
        request.addHeader("X-Request-ID", "req-1");
        request.addHeader("Accept", "text/plain");

        SpringRequestWrapper wrapper = new SpringRequestWrapper(request);

        assertEquals("req-1", wrapper.getAllHeaders().get("X-Request-ID"));
        assertEquals("text/plain", wrapper.getAllHeaders().get("Accept"));
    }
}

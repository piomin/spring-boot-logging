package com.github.piomin;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureRestTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import pl.piomin.logging.MemoryAppender;
import pl.piomin.logging.filter.SpringLoggingFilter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureRestTestClient
public class MainControllerTests {

    @Autowired
    RestTestClient restTestClient;
    MemoryAppender memoryAppender;

    @BeforeEach
    void setup() {
        Logger logger = (Logger) LoggerFactory.getLogger(SpringLoggingFilter.class);
        memoryAppender = new MemoryAppender();
        memoryAppender.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
        logger.setLevel(Level.DEBUG);
        logger.addAppender(memoryAppender);
        memoryAppender.start();
    }

    @Test
    public void findById() {
        restTestClient.get().uri("/test/{id}", 1)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("Hello-1");
        assertEquals(2, memoryAppender.waitForSize(2));
    }

    @Test
    public void findByIdReqParam() {
        restTestClient.get().uri("/test/req-param?id={id}", 1)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("Hello-1");
        assertEquals(2, memoryAppender.waitForSize(2));
        assertFalse(memoryAppender.search("payload=id=1").isEmpty());
    }

    @Test
    public void postById() {
        restTestClient.post().uri("/test").body(1)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("Hello-1");
        assertEquals(2, memoryAppender.waitForSize(2));
        assertFalse(memoryAppender.search("payload=1").isEmpty());
    }

    @Test
    public void postByIdReqParam() {
        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("id", "1");

        restTestClient.post().uri("/test/req-param")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(map)
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class).isEqualTo("Hello-1");
        assertEquals(2, memoryAppender.waitForSize(2));
    }

    @Test
    public void postMultipart() throws IOException {
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("file", getTestFile());

        restTestClient.post().uri("/test/req-file")
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(body)
                .exchange()
                .expectStatus().is2xxSuccessful()
                .expectBody(String.class).value(res -> assertNotNull(res));
        assertEquals(2, memoryAppender.waitForSize(2));
    }

    public Resource getTestFile() throws IOException {
        Path testFile = Files.createTempFile("test-file", ".txt");
        Files.write(testFile, "Hello World !!, This is a test file.".getBytes());
        return new FileSystemResource(testFile.toFile());
    }

}

package com.github.piomin;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.reactive.server.WebTestClient;
import pl.piomin.logging.MemoryAppender;
import pl.piomin.logging.reactive.filter.ReactiveSpringLoggingFilter;
import pl.piomin.logging.reactive.interceptor.RequestLoggingInterceptor;
import pl.piomin.logging.reactive.interceptor.ResponseLoggingInterceptor;

import java.util.List;

abstract class AbstractReactiveLoggingTests {

    @Autowired
    WebTestClient webTestClient;
    MemoryAppender memoryAppender;
    private final List<Logger> loggers = List.of(
            (Logger) LoggerFactory.getLogger(ReactiveSpringLoggingFilter.class),
            (Logger) LoggerFactory.getLogger(RequestLoggingInterceptor.class),
            (Logger) LoggerFactory.getLogger(ResponseLoggingInterceptor.class));

    @BeforeEach
    void setupAppender() {
        memoryAppender = new MemoryAppender();
        memoryAppender.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
        loggers.forEach(logger -> {
            logger.setLevel(Level.DEBUG);
            logger.addAppender(memoryAppender);
        });
        memoryAppender.start();
    }

    @AfterEach
    void removeAppender() {
        loggers.forEach(logger -> logger.detachAppender(memoryAppender));
        memoryAppender.stop();
    }
}

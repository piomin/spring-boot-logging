package com.github.piomin;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.client.RestTestClient;
import pl.piomin.logging.MemoryAppender;
import pl.piomin.logging.filter.SpringLoggingFilter;

abstract class AbstractLoggingTests {

    @Autowired
    RestTestClient restTestClient;
    MemoryAppender memoryAppender;
    private Logger logger;

    @BeforeEach
    void setupAppender() {
        logger = (Logger) LoggerFactory.getLogger(SpringLoggingFilter.class);
        memoryAppender = new MemoryAppender();
        memoryAppender.setContext((LoggerContext) LoggerFactory.getILoggerFactory());
        logger.setLevel(Level.DEBUG);
        logger.addAppender(memoryAppender);
        memoryAppender.start();
    }

    @AfterEach
    void removeAppender() {
        logger.detachAppender(memoryAppender);
        memoryAppender.stop();
    }
}

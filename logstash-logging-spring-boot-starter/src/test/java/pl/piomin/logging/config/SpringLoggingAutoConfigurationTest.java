package pl.piomin.logging.config;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import net.logstash.logback.appender.LogstashTcpSocketAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.web.client.RestTemplate;
import pl.piomin.logging.commons.client.RestClientSetHeaderInterceptor;
import pl.piomin.logging.filter.SpringLoggingFilter;
import pl.piomin.logging.util.UniqueIDGenerator;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SpringLoggingAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class, SpringLoggingAutoConfiguration.class));

    @AfterEach
    void removeLogstashAppender() {
        Logger root = ((LoggerContext) LoggerFactory.getILoggerFactory()).getLogger(Logger.ROOT_LOGGER_NAME);
        Appender<ILoggingEvent> appender = root.getAppender("LOGSTASH");
        if (appender != null) {
            root.detachAppender(appender);
            appender.stop();
        }
    }

    private static Logger root() {
        return ((LoggerContext) LoggerFactory.getILoggerFactory()).getLogger(Logger.ROOT_LOGGER_NAME);
    }

    @Test
    void shouldRegisterDefaultBeansWithoutLogstashAppender() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(UniqueIDGenerator.class);
            assertThat(context).hasSingleBean(SpringLoggingFilter.class);
            assertThat(context).doesNotHaveBean(LogstashTcpSocketAppender.class);
            assertThat(root().getAppender("LOGSTASH")).isNull();
        });
    }

    @Test
    void shouldBindCustomHeaderNames() {
        runner.withPropertyValues(
                        "logging.logstash.request-id-header-name=X-My-Request",
                        "logging.logstash.correlation-id-header-name=X-My-Correlation")
                .run(context -> {
                    UniqueIDGenerator generator = context.getBean(UniqueIDGenerator.class);
                    assertThat(generator.getRequestIdHeaderName()).isEqualTo("X-My-Request");
                    assertThat(generator.getCorrelationIdHeaderName()).isEqualTo("X-My-Correlation");
                });
    }

    @Test
    void shouldRegisterLogstashAppenderWhenEnabled() {
        runner.withPropertyValues(
                        "logging.logstash.enabled=true",
                        "logging.logstash.url=localhost:18500",
                        "spring.application.name=my-app")
                .run(context -> {
                    assertThat(context).hasSingleBean(LogstashTcpSocketAppender.class);
                    LogstashTcpSocketAppender appender = context.getBean(LogstashTcpSocketAppender.class);
                    assertThat(appender.getName()).isEqualTo("LOGSTASH");
                    assertThat(appender.isStarted()).isTrue();
                    assertThat(appender.getDestinations()).hasSize(1);
                    assertThat(appender.getDestinations().get(0).getPort()).isEqualTo(18500);
                    assertThat(appender.getSsl()).isNull();
                    assertThat(root().getAppender("LOGSTASH")).isSameAs(appender);
                    assertThat(appender.getEncoder().toString()).isNotNull();
                });
    }

    @Test
    void shouldConfigureSslWhenTrustStoreProvided() throws IOException, GeneralSecurityException {
        File trustStore = Files.createTempFile("truststore", ".p12").toFile();
        trustStore.deleteOnExit();
        KeyStore keyStore = KeyStore.getInstance("PKCS12");
        keyStore.load(null, null);
        try (FileOutputStream out = new FileOutputStream(trustStore)) {
            keyStore.store(out, "changeit".toCharArray());
        }

        runner.withPropertyValues(
                        "logging.logstash.enabled=true",
                        "logging.logstash.url=localhost:18500",
                        "logging.logstash.trust-store-location=file:" + trustStore.getAbsolutePath(),
                        "logging.logstash.trust-store-password=changeit")
                .run(context -> {
                    LogstashTcpSocketAppender appender = context.getBean(LogstashTcpSocketAppender.class);
                    assertThat(appender.getSsl()).isNotNull();
                    assertThat(appender.getSsl().getTrustStore().getLocation())
                            .isEqualTo("file:" + trustStore.getAbsolutePath());
                });
    }

    @Test
    void shouldAddHeaderInterceptorToExistingRestTemplateAndKeepOthers() {
        runner.withUserConfiguration(CustomRestTemplateConfig.class)
                .run(context -> {
                    RestTemplate restTemplate = context.getBean("customRestTemplate", RestTemplate.class);
                    List<ClientHttpRequestInterceptor> interceptors = restTemplate.getInterceptors();
                    assertThat(interceptors).hasSize(2);
                    assertThat(interceptors.get(0)).isSameAs(CustomRestTemplateConfig.CUSTOM);
                    assertThat(interceptors.get(1)).isInstanceOf(RestClientSetHeaderInterceptor.class);
                });
    }

    @Configuration
    static class CustomRestTemplateConfig {

        static final ClientHttpRequestInterceptor CUSTOM = (request, body, execution) -> execution.execute(request, body);

        @Bean
        RestTemplate customRestTemplate() {
            RestTemplate restTemplate = new RestTemplate();
            restTemplate.getInterceptors().add(CUSTOM);
            return restTemplate;
        }
    }
}

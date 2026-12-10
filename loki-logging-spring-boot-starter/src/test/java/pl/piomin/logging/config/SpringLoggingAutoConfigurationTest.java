package pl.piomin.logging.config;

import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.Appender;
import com.github.loki4j.logback.Loki4jAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.context.ConfigurationPropertiesAutoConfiguration;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestTemplate;
import pl.piomin.logging.commons.client.RestClientSetHeaderInterceptor;
import pl.piomin.logging.filter.SpringLoggingFilter;
import pl.piomin.logging.util.UniqueIDGenerator;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SpringLoggingAutoConfigurationTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ConfigurationPropertiesAutoConfiguration.class,
                    SpringLoggingAutoConfiguration.class));

    @AfterEach
    void removeLokiAppender() {
        Logger root = root();
        Appender<ILoggingEvent> appender = root.getAppender("LOKI");
        if (appender != null) {
            root.detachAppender(appender);
            appender.stop();
        }
    }

    private static Logger root() {
        return ((LoggerContext) LoggerFactory.getILoggerFactory()).getLogger(Logger.ROOT_LOGGER_NAME);
    }

    @Test
    void shouldRegisterDefaultBeans() {
        runner.run(context -> {
            assertThat(context).hasSingleBean(UniqueIDGenerator.class);
            assertThat(context).hasSingleBean(SpringLoggingFilter.class);
            assertThat(context).hasSingleBean(RestClient.class);
        });
    }

    @Test
    void shouldRegisterLokiAppenderByDefault() {
        runner.withPropertyValues("spring.application.name=my-app")
                .run(context -> {
                    assertThat(context).hasSingleBean(Loki4jAppender.class);
                    Loki4jAppender appender = context.getBean(Loki4jAppender.class);
                    assertThat(appender.getName()).isEqualTo("LOKI");
                    assertThat(appender.isStarted()).isTrue();
                    assertThat(root().getAppender("LOKI")).isSameAs(appender);
                });
    }

    @Test
    void shouldNotRegisterLokiAppenderWhenDisabled() {
        runner.withPropertyValues("logging.loki.enabled=false")
                .run(context -> {
                    assertThat(context).doesNotHaveBean(Loki4jAppender.class);
                    assertThat(root().getAppender("LOKI")).isNull();
                });
    }

    @Test
    void shouldBindCustomHeaderNames() {
        runner.withPropertyValues(
                        "logging.loki.enabled=false",
                        "logging.loki.request-id-header-name=X-My-Request",
                        "logging.loki.correlation-id-header-name=X-My-Correlation")
                .run(context -> {
                    UniqueIDGenerator generator = context.getBean(UniqueIDGenerator.class);
                    assertThat(generator.getRequestIdHeaderName()).isEqualTo("X-My-Request");
                    assertThat(generator.getCorrelationIdHeaderName()).isEqualTo("X-My-Correlation");
                });
    }

    @Test
    void shouldAddHeaderInterceptorToExistingRestTemplateAndKeepOthers() {
        runner.withPropertyValues("logging.loki.enabled=false")
                .withUserConfiguration(CustomRestTemplateConfig.class)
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

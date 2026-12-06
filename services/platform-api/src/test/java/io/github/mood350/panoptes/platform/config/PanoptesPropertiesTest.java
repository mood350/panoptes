package io.github.mood350.panoptes.platform.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.boot.validation.autoconfigure.ValidationAutoConfiguration;
import org.springframework.context.annotation.Configuration;

class PanoptesPropertiesTest {

    @Configuration
    @EnableConfigurationProperties(PanoptesProperties.class)
    static class Config {}

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(ValidationAutoConfiguration.class))
            .withUserConfiguration(Config.class);

    @Test
    void missingRiskEngineUrlStopsStartup() {
        runner.run(ctx -> assertThat(ctx).hasFailed());
    }

    @Test
    void validRiskEngineUrlIsBound() {
        runner.withPropertyValues("panoptes.risk-engine.base-url=http://risk-engine:8000")
                .run(ctx -> assertThat(ctx.getBean(PanoptesProperties.class).riskEngine().baseUrl())
                        .hasHost("risk-engine"));
    }
}

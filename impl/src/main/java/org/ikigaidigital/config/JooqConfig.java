package org.ikigaidigital.config;

import org.jooq.conf.RenderQuotedNames;
import org.springframework.boot.autoconfigure.jooq.DefaultConfigurationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class JooqConfig {

    @Bean
    DefaultConfigurationCustomizer jooqConfigurationCustomizer() {

        return configuration -> configuration.settings()
                .withRenderQuotedNames(RenderQuotedNames.NEVER);
    }
}

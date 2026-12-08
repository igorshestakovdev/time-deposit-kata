package org.ikigaidigital.config;

import lombok.RequiredArgsConstructor;
import org.ikigaidigital.config.props.ClockProperties;
import org.ikigaidigital.service.InterestCalculator;
import org.ikigaidigital.service.impl.InterestCalculatorImpl;
import org.ikigaidigital.utils.TimeDepositCalculator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration
@RequiredArgsConstructor
@EnableConfigurationProperties(ClockProperties.class)
public class CalculatorConfig {

    private final ClockProperties clockProperties;

    @Bean
    Clock clock() {

        return Clock.system(clockProperties.getZone());
    }

    @Bean
    TimeDepositCalculator timeDepositCalculator() {

        return new TimeDepositCalculator();
    }

    @Bean
    InterestCalculator interestCalculator(TimeDepositCalculator timeDepositCalculator) {

        return new InterestCalculatorImpl(timeDepositCalculator);
    }
}

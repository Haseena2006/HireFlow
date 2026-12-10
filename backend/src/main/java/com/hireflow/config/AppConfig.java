package com.hireflow.config;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    /** Single source of "now" so business rules (and tests) can control time. */
    @Bean
    public Clock clock(AppProperties props) {
        return Clock.system(ZoneId.of(props.getTimezone()));
    }
}

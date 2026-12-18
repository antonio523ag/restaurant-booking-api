package org.elis.restaurant.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Orologio iniettabile: nei test si può sostituire con {@code Clock.fixed(...)}
 * per rendere deterministico il controllo "data nel passato".
 */
@Configuration
public class ClockConfig {

    @Bean
    public Clock clock() {
        return Clock.system(ZoneId.of("Europe/Rome"));
    }
}

package com.tdb.vazhipadu.common;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClockConfig {

    /** Temple business days are counted in Indian Standard Time. */
    public static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    @Bean
    Clock clock() {
        return Clock.system(IST);
    }
}

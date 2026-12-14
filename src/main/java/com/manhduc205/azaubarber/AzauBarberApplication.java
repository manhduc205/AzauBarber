package com.manhduc205.azaubarber;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.context.annotation.Bean;

import java.time.Clock;
import java.time.ZoneId;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class AzauBarberApplication {

    public static void main(String[] args) {
        SpringApplication.run(AzauBarberApplication.class, args);
    }

    @Bean
    Clock shopClock() {
        return Clock.system(ZoneId.of("Asia/Ho_Chi_Minh"));
    }
}

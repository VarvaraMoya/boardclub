package ru.fa.boardclub;

import java.time.Clock;
import java.time.ZoneId;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class BoardClubApplication {
    public static void main(String[] args) {
        SpringApplication.run(BoardClubApplication.class, args);
    }

    @Bean
    Clock clubClock() {
        return Clock.system(ZoneId.of("Europe/Moscow"));
    }
}

package ru.fa.boardclub;

import java.time.*;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.*;
import org.springframework.context.annotation.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(ClubIntegrationTest.Dates.class)
abstract class ClubIntegrationTest {
    static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 1, 15, 0);
    static final String PASSWORD = "ClubTest2026!";
    @TestConfiguration
    static class Dates {
        @Bean @Primary Clock fixedTime() {
            ZoneId zone = ZoneId.of("Europe/Moscow");
            return Clock.fixed(NOW.atZone(zone).toInstant(), zone);
        }
    }
    @DynamicPropertySource
    static void postgres(DynamicPropertyRegistry properties) { PostgresTestSchema.configure(properties); }

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired Accounts accounts;
    @Autowired ClubUsers users;
    @Autowired Games games;
    @Autowired Meetings meetings;
    @Autowired Bookings bookings;
    @Autowired Catalog catalog;
    @Autowired MeetingService service;
    @Autowired Statistics statistics;
    @Autowired PasswordEncoder encoder;
    @Autowired Clock clock;

    ClubUser player;
    ClubUser guest;
    ClubUser staff;
    ClubUser admin;
    Game game;
    Meeting meeting;
    private static String passwordHash;

    @BeforeEach
    void fixtures() {
        assertThat(jdbc.queryForObject("select current_schema()", String.class)).isEqualTo(PostgresTestSchema.NAME);
        jdbc.execute("truncate table booking, club_meeting, game, club_user restart identity");
        if (passwordHash == null) passwordHash = encoder.encode(PASSWORD);
        player = account("player", Role.MEMBER);
        guest = account("guest", Role.MEMBER);
        staff = account("staff", Role.STAFF);
        admin = account("admin", Role.ADMIN);
        game = catalog.save(null, new GameForm("Шахматы", "Стратегия", 2, 2, 45, "Партия за одним столом."));
        meeting = meetingAt(NOW.plusDays(1), 2);
    }

    ClubUser account(String login, Role role) {
        return users.saveAndFlush(new ClubUser(login, "Имя " + login, passwordHash, role));
    }

    Meeting meetingAt(LocalDateTime start, int capacity) {
        Meeting event = new Meeting();
        event.update(game, new MeetingForm(game.getId(), start, "Зал А", capacity));
        return meetings.saveAndFlush(event);
    }

    RequestPostProcessor as(ClubUser account) {
        return user(account.getLogin()).roles(account.getRole().name());
    }
}

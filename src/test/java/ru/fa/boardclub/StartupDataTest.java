package ru.fa.boardclub;

import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import static org.assertj.core.api.Assertions.*;

class StartupDataTest extends ClubIntegrationTest {
    private final DefaultApplicationArguments args = new DefaultApplicationArguments(new String[0]);

    @Test
    void demoProducesUsableScheduleAndDoesNotDuplicateData() {
        jdbc.execute("truncate table booking, club_meeting, game, club_user restart identity");
        DemoData demo = new DemoData(users,games,meetings,bookings,encoder,clock);
        demo.run(args);
        assertThat(games.count()).isEqualTo(6);
        assertThat(meetings.count()).isEqualTo(4);
        assertThat(users.count()).isEqualTo(4);
        assertThat(bookings.count()).isEqualTo(3);
        assertThat(service.schedule("",false,"early")).hasSize(3);
        assertThat(encoder.matches("ClubDemo2026!",users.findByLogin("staff").orElseThrow().getPasswordHash())).isTrue();
        demo.run(args);
        assertThat(games.count()).isEqualTo(6);
        assertThat(bookings.count()).isEqualTo(3);
    }

    @Test
    void bootstrapAdminRequiresConfiguredPasswordAndPreservesExistingAccount() {
        jdbc.execute("truncate table booking, club_meeting, game, club_user restart identity");
        new AdminSetup(users,encoder,"").run(args);
        assertThat(users.count()).isZero();
        assertThatThrownBy(() -> new AdminSetup(users,encoder,"tiny").run(args)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AdminSetup(users,encoder,"я".repeat(37)).run(args)).isInstanceOf(IllegalArgumentException.class);
        new AdminSetup(users,encoder,"GoodPassword2026").run(args);
        assertThat(users.findByLogin("admin").orElseThrow().getRole()).isEqualTo(Role.ADMIN);
        new AdminSetup(users,encoder,"AnotherPassword2026").run(args);
        assertThat(encoder.matches("GoodPassword2026",users.findByLogin("admin").orElseThrow().getPasswordHash())).isTrue();
    }
}

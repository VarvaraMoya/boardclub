package ru.fa.boardclub;

import java.time.*;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class StatisticsWebTest extends ClubIntegrationTest {
    @Test
    void averageFillWeightsEachMeetingEquallyAndWaitUsesStartedMeetings() {
        Meeting past = meetingAt(NOW.minusHours(1),4);
        bookings.save(new Booking(past,player,past.getStartsAt().minusMinutes(90)));
        bookings.save(new Booking(past,guest,past.getStartsAt().minusMinutes(30)));
        // The future meeting has 2 seats and one booking. Third meeting has no bookings.
        service.join(meeting.getId(),"player");
        meetingAt(NOW.plusDays(2),8);
        meetingAt(NOW.plusMonths(2),1);
        Statistics.Summary s = statistics.forPeriod(NOW.toLocalDate(),NOW.toLocalDate().plusDays(2));
        assertThat(s.games()).isOne();
        assertThat(s.meetings()).hasSize(3);
        assertThat(s.averageFill()).isCloseTo(100.0 / 3.0, within(0.000001));
        assertThat(s.leadMinutes()).isEqualTo(60.0);
    }

    @Test
    void inclusiveEndDateAndEmptyPeriods() {
        LocalDate day = NOW.toLocalDate().plusDays(5);
        Meeting midnight = meetingAt(day.atStartOfDay(),4);
        Meeting last = meetingAt(day.atTime(23,59,59),4);
        meetingAt(day.plusDays(1).atStartOfDay(),4);
        Statistics.Summary report = statistics.forPeriod(day,day);
        assertThat(report.meetings()).extracting(MeetingRow::id).containsExactly(midnight.getId(),last.getId());
        assertThat(report.averageFill()).isZero();
        assertThat(report.leadMinutes()).isNull();
        Statistics.Summary empty = statistics.forPeriod(day.plusYears(1),day.plusYears(1));
        assertThat(empty.meetings()).isEmpty();
        assertThat(empty.averageFill()).isNull();
    }

    @Test
    void staffSeesClubStatsAndAdminAlsoSeesUserCounts() throws Exception {
        mvc.perform(get("/manage/statistics").with(as(staff))).andExpect(status().isOk())
            .andExpect(content().string(containsString("Средняя заполненность")))
            .andExpect(content().string(not(containsString("Пользователи системы"))));
        mvc.perform(get("/manage/statistics").with(as(admin)).param("from","2026-12-01").param("to","2026-12-31"))
            .andExpect(status().isOk()).andExpect(model().attribute("totalUsers",4L))
            .andExpect(content().string(containsString("Участник · 2")));
        mvc.perform(get("/manage/statistics").with(as(player))).andExpect(status().isForbidden());
    }

    @Test
    void reversedOrInvalidDateGetsReadableResponse() throws Exception {
        mvc.perform(get("/manage/statistics").with(as(staff)).param("from","2026-12-15").param("to","2026-12-01"))
            .andExpect(status().isBadRequest()).andExpect(content().string(containsString("Проверьте даты")));
        mvc.perform(get("/manage/statistics").with(as(staff)).param("from","нет"))
            .andExpect(status().isBadRequest());
        assertThatThrownBy(() -> statistics.forPeriod(LocalDate.of(0,1,1), NOW.toLocalDate()))
            .isInstanceOf(RuleViolation.class);
        assertThatThrownBy(() -> statistics.forPeriod(NOW.toLocalDate(),LocalDate.of(9999,1,1)))
            .isInstanceOf(RuleViolation.class);
    }
}

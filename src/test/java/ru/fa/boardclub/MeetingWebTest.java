package ru.fa.boardclub;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class MeetingWebTest extends ClubIntegrationTest {
    private MockHttpServletRequestBuilder form(String path, LocalDateTime start, int capacity) {
        return post(path).with(as(staff)).with(csrf()).param("gameId", game.getId().toString())
            .param("startsAt",start.toString()).param("room","Гостиная").param("capacity",String.valueOf(capacity));
    }
    private String manage() { return "/manage/meetings/" + meeting.getId(); }
    private String join() { return "/meetings/" + meeting.getId() + "/join"; }

    @Test
    void staffCanCreateAndEditMeeting() throws Exception {
        mvc.perform(get("/manage/meetings/new").with(as(staff))).andExpect(status().isOk())
            .andExpect(content().string(containsString("Шахматы")));
        mvc.perform(form("/manage/meetings",NOW.plusDays(3),4)).andExpect(redirectedUrl("/meetings"));
        assertThat(meetings.count()).isEqualTo(2);
        mvc.perform(get(manage() + "/edit").with(as(staff))).andExpect(status().isOk());
        mvc.perform(form(manage(),NOW.plusDays(2),5)).andExpect(redirectedUrl("/meetings"));
        Meeting edited = service.get(meeting.getId());
        assertThat(edited.getCapacity()).isEqualTo(5);
        assertThat(edited.getRoom()).isEqualTo("Гостиная");
        assertThat(edited.getStartsAt()).isEqualTo(NOW.plusDays(2));
    }

    @Test
    void rejectsInvalidDatesMissingGameAndZeroCapacity() throws Exception {
        mvc.perform(form("/manage/meetings",NOW,3)).andExpect(model().attributeHasErrors("form"));
        mvc.perform(form("/manage/meetings",NOW.plusHours(1),0)).andExpect(model().attributeHasFieldErrors("form","capacity"));
        mvc.perform(post("/manage/meetings").with(as(staff)).with(csrf()).param("gameId","9999")
            .param("startsAt",NOW.plusDays(3).toString()).param("room","Зал").param("capacity","3"))
            .andExpect(model().attributeHasErrors("form")).andExpect(content().string(containsString("больше нет")));
        assertThat(meetings.count()).isOne();
    }

    @Test
    void capacityCannotBeReducedBelowCurrentBookings() throws Exception {
        service.join(meeting.getId(),"player");
        service.join(meeting.getId(),"guest");
        mvc.perform(form(manage(),NOW.plusDays(1),1)).andExpect(model().attributeHasErrors("form"))
            .andExpect(content().string(containsString("меньше числа записавшихся")));
        assertThat(service.get(meeting.getId()).getCapacity()).isEqualTo(2);
    }

    @Test
    void deletionNeedsConfirmationAndRemovesRelatedBookings() throws Exception {
        service.join(meeting.getId(),"player");
        mvc.perform(get(manage() + "/delete").with(as(staff))).andExpect(status().isOk())
            .andExpect(content().string(containsString("Связанных записей: 1")));
        mvc.perform(post(manage() + "/delete").with(as(staff)).with(csrf())).andExpect(flash().attributeExists("problem"));
        assertThat(bookings.count()).isOne();
        mvc.perform(post(manage() + "/delete").with(as(staff)).with(csrf()).param("confirmed","true"))
            .andExpect(redirectedUrl("/meetings"));
        assertThat(meetings.count()).isZero();
        assertThat(bookings.count()).isZero();
        assertThat(games.count()).isOne();
    }

    @Test
    void participantJoinsThenCancelsOnlyOwnBooking() throws Exception {
        mvc.perform(post(join()).with(as(player)).with(csrf())).andExpect(flash().attributeExists("notice"));
        mvc.perform(post(join()).with(as(player)).with(csrf())).andExpect(flash().attributeExists("problem"));
        mvc.perform(get("/my").with(as(player))).andExpect(status().isOk())
            .andExpect(content().string(containsString("Шахматы")));
        mvc.perform(get("/my").with(as(guest))).andExpect(content().string(containsString("У вас пока нет записей")));
        mvc.perform(post("/my/" + meeting.getId() + "/cancel").with(as(guest)).with(csrf()))
            .andExpect(flash().attributeExists("problem"));
        assertThat(bookings.count()).isOne();
        mvc.perform(post("/my/" + meeting.getId() + "/cancel").with(as(player)).with(csrf()))
            .andExpect(flash().attributeExists("notice"));
        assertThat(bookings.count()).isZero();
    }

    @Test
    void historyAndScheduleRespectTimeAndLocationFilters() throws Exception {
        meetingAt(NOW.minusDays(1),2);
        assertThat(service.schedule("",false,"early")).hasSize(1);
        var history = service.schedule("зал",true,"late");
        assertThat(history).hasSize(2);
        assertThat(history.getFirst().id()).isEqualTo(meeting.getId());
        assertThat(history.getLast().startsAt()).isBefore(NOW);
        mvc.perform(get("/meetings").param("all","true").param("sort","late").with(as(player)))
            .andExpect(status().isOk()).andExpect(content().string(containsString("Завершена")));
        mvc.perform(get("/meetings").param("q","нет такого зала").with(as(staff)))
            .andExpect(content().string(containsString("Встречи не найдены")));
    }

    @Test
    void staffDirectorySearchesByNameLoginGameAndRoomAndOrdersByDate() throws Exception {
        Meeting other = meetingAt(NOW.plusDays(4),3);
        service.join(meeting.getId(),"player");
        service.join(other.getId(),"guest");
        for (String term : new String[]{"Имя player","player","шах","зал"}) {
            mvc.perform(get("/manage/bookings").with(as(staff)).param("q",term))
                .andExpect(status().isOk()).andExpect(content().string(containsString("Имя player")));
        }
        String html = mvc.perform(get("/manage/bookings").with(as(admin)).param("sort","late"))
            .andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        assertThat(html.indexOf("Имя guest")).isBetween(0,html.indexOf("Имя player") - 1);
        mvc.perform(get("/manage/bookings").with(as(player))).andExpect(status().isForbidden());
    }

    @Test
    void memberCannotManageMeetingsAndStaffCannotJoin() throws Exception {
        mvc.perform(form("/manage/meetings",NOW.plusDays(1),2).with(as(player))).andExpect(status().isForbidden());
        mvc.perform(post(join()).with(as(staff)).with(csrf())).andExpect(status().isForbidden());
        assertThat(bookings.count()).isZero();
    }
}

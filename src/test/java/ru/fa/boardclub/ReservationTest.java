package ru.fa.boardclub;

import java.util.List;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import static org.assertj.core.api.Assertions.*;

class ReservationTest extends ClubIntegrationTest {
    @Test
    void concurrentMembersCannotClaimSameLastSeat() throws Exception {
        Meeting last = meetingAt(NOW.plusHours(2),1);
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<String> a = pool.submit(() -> reserve(last, "player", start));
            Future<String> b = pool.submit(() -> reserve(last, "guest", start));
            assertThat(List.of(a.get(10, TimeUnit.SECONDS), b.get(10, TimeUnit.SECONDS)))
                .containsExactlyInAnyOrder("Место получено", "На этой встрече уже нет свободных мест.");
        } finally {
            pool.shutdownNow();
        }
        assertThat(bookings.countByMeetingId(last.getId())).isOne();
        MeetingRow row = service.schedule("",false,"early").stream()
            .filter(m -> m.id().equals(last.getId())).findFirst().orElseThrow();
        assertThat(row.free()).isZero();
    }

    private String reserve(Meeting event, String login, CyclicBarrier start) throws Exception {
        start.await(5, TimeUnit.SECONDS);
        try {
            service.join(event.getId(),login);
            return "Место получено";
        } catch (RuleViolation conflict) {
            return conflict.getMessage();
        }
    }

    @Test
    void simultaneousRepeatedSubmissionCreatesOnlyOneBooking() throws Exception {
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<String> a = pool.submit(() -> reserve(meeting,"player",start));
            Future<String> b = pool.submit(() -> reserve(meeting,"player",start));
            assertThat(List.of(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS)))
                .containsExactlyInAnyOrder("Место получено","Вы уже записаны на эту встречу.");
        } finally {
            pool.shutdownNow();
        }
        assertThat(bookings.count()).isOne();
    }

    @Test
    void cancelledSeatCanBeBookedByAnotherParticipant() {
        Meeting last = meetingAt(NOW.plusHours(6),1);
        service.join(last.getId(),"player");
        assertThatThrownBy(() -> service.join(last.getId(),"guest")).isInstanceOf(RuleViolation.class);
        service.cancel(last.getId(),"player");
        service.join(last.getId(),"guest");
        assertThat(bookings.findByMeetingIdAndUserLogin(last.getId(),"guest")).isPresent();
    }

    @Test
    void startedMeetingRejectsChangeJoinAndCancellation() {
        Meeting past = meetingAt(NOW,4);
        bookings.save(new Booking(past,player,NOW.minusHours(2)));
        assertThatThrownBy(() -> service.join(past.getId(),"guest")).isInstanceOf(RuleViolation.class);
        assertThatThrownBy(() -> service.cancel(past.getId(),"player")).isInstanceOf(RuleViolation.class);
        assertThatThrownBy(() -> service.save(past.getId(),new MeetingForm(game.getId(), NOW.plusDays(1),"Иной зал",4)))
            .isInstanceOf(RuleViolation.class);
        assertThat(bookings.count()).isOne();
        assertThat(service.get(past.getId()).getStartsAt()).isEqualTo(NOW);
    }

    @Test
    void missingObjectAndInvalidRoleAreRejectedByService() {
        assertThatThrownBy(() -> service.get(99999)).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.join(99999,"player")).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> service.join(meeting.getId(),"staff")).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> catalog.remove(99999)).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> accounts.changeRole(99999,Role.MEMBER,"admin")).isInstanceOf(ResponseStatusException.class);
        assertThatThrownBy(() -> accounts.changeRole(guest.getId(),Role.ADMIN,"staff")).isInstanceOf(ResponseStatusException.class);
    }

    @Test
    void databaseEnforcesUniqueBookingAndPositiveCapacity() {
        service.join(meeting.getId(),"player");
        assertThatThrownBy(() -> bookings.saveAndFlush(new Booking(meeting,player,NOW)))
            .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("update club_meeting set capacity = 0 where id = ?", meeting.getId()))
            .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(bookings.count()).isOne();
        assertThat(service.get(meeting.getId()).getCapacity()).isEqualTo(2);
    }
}

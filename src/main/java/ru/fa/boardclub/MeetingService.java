package ru.fa.boardclub;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class MeetingService {
    private final Meetings meetings;
    private final Games games;
    private final Bookings bookings;
    private final ClubUsers users;
    private final Clock clock;

    public MeetingService(Meetings meetings, Games games, Bookings bookings, ClubUsers users, Clock clock) {
        this.meetings = meetings;
        this.games = games;
        this.bookings = bookings;
        this.users = users;
        this.clock = clock;
    }

    public List<MeetingRow> schedule(String query, boolean allDates, String sort) {
        Sort order = sort.equals("late") ? Sort.by("startsAt").descending() : Sort.by("startsAt");
        return meetings.schedule(query.strip(), allDates, LocalDateTime.now(clock), order.and(Sort.by("id")));
    }

    public Meeting get(long id) {
        return meetings.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    @Transactional
    public Meeting save(Long id, MeetingForm form) {
        Meeting meeting = id == null ? new Meeting() : locked(id);
        if (id != null) requireFuture(meeting.getStartsAt());
        requireFuture(form.startsAt());
        Game game = games.findById(form.gameId())
                .orElseThrow(() -> new RuleViolation("Выбранной игры больше нет в каталоге."));
        if (id != null && form.capacity() < bookings.countByMeetingId(id)) {
            throw new RuleViolation("Вместимость меньше числа записавшихся участников.");
        }
        meeting.update(game, form);
        return meetings.saveAndFlush(meeting);
    }

    @Transactional
    public void remove(long id, boolean confirmed) {
        if (!confirmed) throw new RuleViolation("Подтвердите удаление встречи вместе с её записями.");
        meetings.delete(locked(id));
        meetings.flush();
    }

    @Transactional
    public void join(long meetingId, String login) {
        Meeting meeting = locked(meetingId);
        requireFuture(meeting.getStartsAt());
        ClubUser user = users.findByLogin(login).orElseThrow();
        if (user.getRole() != Role.MEMBER) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        if (bookings.existsByMeetingIdAndUserId(meetingId, user.getId())) {
            throw new RuleViolation("Вы уже записаны на эту встречу.");
        }
        if (bookings.countByMeetingId(meetingId) >= meeting.getCapacity()) {
            throw new RuleViolation("На этой встрече уже нет свободных мест.");
        }
        bookings.saveAndFlush(new Booking(meeting, user, LocalDateTime.now(clock)));
    }

    @Transactional
    public void cancel(long meetingId, String login) {
        Meeting meeting = locked(meetingId);
        requireFuture(meeting.getStartsAt());
        Booking own = bookings.findByMeetingIdAndUserLogin(meetingId, login)
                .orElseThrow(() -> new RuleViolation("У вас нет записи на эту встречу."));
        bookings.delete(own);
    }

    private Meeting locked(long id) {
        return meetings.lockById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    private void requireFuture(LocalDateTime startsAt) {
        if (!startsAt.isAfter(LocalDateTime.now(clock))) {
            throw new RuleViolation("Время начала уже наступило. Операция доступна только для будущей встречи.");
        }
    }
}

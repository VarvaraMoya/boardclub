package ru.fa.boardclub;

import java.time.*;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
public class Statistics {
    public record Summary(long games, List<MeetingRow> meetings, Double averageFill, Double leadMinutes) {}

    private final Games games;
    private final Meetings meetings;
    private final Bookings bookings;
    private final Clock clock;

    public Statistics(Games games, Meetings meetings, Bookings bookings, Clock clock) {
        this.games = games;
        this.meetings = meetings;
        this.bookings = bookings;
        this.clock = clock;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public Summary forPeriod(LocalDate from, LocalDate to) {
        if (to.isBefore(from) || to.getYear() > 9998 || from.getYear() < 1) {
            throw new RuleViolation("Проверьте даты периода. Конец должен совпадать с началом или следовать за ним.");
        }
        LocalDateTime start = from.atStartOfDay();
        LocalDateTime end = to.plusDays(1).atStartOfDay();
        List<MeetingRow> rows = meetings.inPeriod(start, end);
        Double fill = rows.isEmpty() ? null : rows.stream().mapToDouble(MeetingRow::percent).average().getAsDouble();
        return new Summary(games.count(), rows, fill, bookings.leadMinutes(start, end, LocalDateTime.now(clock)));
    }
}

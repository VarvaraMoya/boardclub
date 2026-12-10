package ru.fa.boardclub;

import java.time.LocalDateTime;

public record MeetingRow(Long id, String title, String room, LocalDateTime startsAt, int capacity, long taken) {
    public long free() { return capacity - taken; }
    public double percent() { return 100.0 * taken / capacity; }
}

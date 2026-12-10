package ru.fa.boardclub;

import jakarta.validation.constraints.*;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;

public record MeetingForm(
    @NotNull Long gameId,
    @NotNull @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startsAt,
    @NotBlank @Size(max = 80) String room,
    @NotNull @Min(1) @Max(100) Integer capacity
) {
    static MeetingForm from(Meeting m) {
        return new MeetingForm(m.getGame().getId(), m.getStartsAt(), m.getRoom(), m.getCapacity());
    }
}

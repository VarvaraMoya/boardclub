package ru.fa.boardclub;

import jakarta.validation.constraints.*;

public record GameForm(
    @NotBlank @Size(max = 100) String title,
    @NotBlank @Size(max = 50) String genre,
    @NotNull @Min(1) @Max(100) Integer minPlayers,
    @NotNull @Min(1) @Max(100) Integer maxPlayers,
    @NotNull @Min(1) @Max(1440) Integer minutes,
    @NotBlank @Size(max = 1500) String description
) {
    static GameForm from(Game g) {
        return new GameForm(g.getTitle(), g.getGenre(), g.getMinPlayers(),
                g.getMaxPlayers(), g.getMinutes(), g.getDescription());
    }
}

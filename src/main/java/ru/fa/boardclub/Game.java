package ru.fa.boardclub;

import jakarta.persistence.*;

@Entity
@Table(name = "game")
public class Game {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String title;
    private String genre;
    private int minPlayers;
    private int maxPlayers;
    private int minutes;
    private String description;

    protected Game() {}

    void update(GameForm form) {
        title = form.title().strip();
        genre = form.genre().strip();
        minPlayers = form.minPlayers();
        maxPlayers = form.maxPlayers();
        minutes = form.minutes();
        description = form.description().strip();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getGenre() { return genre; }
    public int getMinPlayers() { return minPlayers; }
    public int getMaxPlayers() { return maxPlayers; }
    public int getMinutes() { return minutes; }
    public String getDescription() { return description; }
}

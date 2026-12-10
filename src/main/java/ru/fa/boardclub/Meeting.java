package ru.fa.boardclub;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "club_meeting")
public class Meeting {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "game_id")
    private Game game;
    private LocalDateTime startsAt;
    private String room;
    private int capacity;

    protected Meeting() {}

    void update(Game selected, MeetingForm form) {
        game = selected;
        startsAt = form.startsAt();
        room = form.room().strip();
        capacity = form.capacity();
    }

    public Long getId() { return id; }
    public Game getGame() { return game; }
    public LocalDateTime getStartsAt() { return startsAt; }
    public String getRoom() { return room; }
    public int getCapacity() { return capacity; }
}

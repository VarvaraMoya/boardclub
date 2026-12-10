package ru.fa.boardclub;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "booking")
public class Booking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    @JoinColumn(name = "meeting_id")
    private Meeting meeting;
    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private ClubUser user;
    private LocalDateTime bookedAt;

    protected Booking() {}

    Booking(Meeting meeting, ClubUser user, LocalDateTime bookedAt) {
        this.meeting = meeting;
        this.user = user;
        this.bookedAt = bookedAt;
    }

    public Long getId() { return id; }
    public Meeting getMeeting() { return meeting; }
    public ClubUser getUser() { return user; }
    public LocalDateTime getBookedAt() { return bookedAt; }
}

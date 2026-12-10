package ru.fa.boardclub;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.domain.Sort;

public interface Meetings extends JpaRepository<Meeting, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Meeting m where m.id = :id")
    Optional<Meeting> lockById(long id);

    boolean existsByGameId(long gameId);

    @Query("""
        select new ru.fa.boardclub.MeetingRow(m.id, g.title, m.room, m.startsAt, m.capacity, count(b.id))
        from Meeting m join m.game g left join Booking b on b.meeting = m
        where (locate(lower(:q), lower(g.title)) > 0 or locate(lower(:q), lower(m.room)) > 0)
          and (:allDates = true or m.startsAt > :now)
        group by m.id, g.title, m.room, m.startsAt, m.capacity
        """)
    List<MeetingRow> schedule(String q, boolean allDates, LocalDateTime now, Sort sort);

    @Query("""
        select new ru.fa.boardclub.MeetingRow(m.id, g.title, m.room, m.startsAt, m.capacity, count(b.id))
        from Meeting m join m.game g left join Booking b on b.meeting = m
        where m.startsAt >= :fromDate and m.startsAt < :until
        group by m.id, g.title, m.room, m.startsAt, m.capacity
        order by m.startsAt, m.id
        """)
    List<MeetingRow> inPeriod(LocalDateTime fromDate, LocalDateTime until);
}

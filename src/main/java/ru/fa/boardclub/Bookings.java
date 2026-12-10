package ru.fa.boardclub;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.*;

public interface Bookings extends JpaRepository<Booking, Long> {
    long countByMeetingId(long meetingId);
    boolean existsByMeetingIdAndUserId(long meetingId, long userId);
    Optional<Booking> findByMeetingIdAndUserLogin(long meetingId, String login);

    @Query("""
        select b from Booking b join fetch b.meeting m join fetch m.game join fetch b.user
        where b.user.login = :login order by m.startsAt desc, b.id
        """)
    List<Booking> forUser(String login);

    @Query("""
        select b from Booking b join fetch b.meeting m join fetch m.game g join fetch b.user u
        where locate(lower(:q),lower(u.displayName)) > 0 or locate(lower(:q), lower(u.login)) > 0
           or locate(lower(:q),lower(g.title)) > 0 or locate(lower(:q),lower(m.room)) > 0
        """)
    List<Booking> directory(String q, Sort sort);

    @Query(value = """
        select avg(extract(epoch from (m.starts_at - b.booked_at)) / 60.0)
        from booking b join club_meeting m on m.id = b.meeting_id
        where m.starts_at >= :start and m.starts_at < :end and m.starts_at <= :now
        """, nativeQuery = true)
    Double leadMinutes(LocalDateTime start, LocalDateTime end, LocalDateTime now);
}

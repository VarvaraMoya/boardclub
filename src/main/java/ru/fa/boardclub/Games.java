package ru.fa.boardclub;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.*;

public interface Games extends JpaRepository<Game, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select g from Game g where g.id = :id")
    Optional<Game> lockById(long id);

    Optional<Game> findByTitleIgnoreCase(String title);
    List<Game> findAllByOrderByTitle();

    @Query("""
        select g from Game g
        where locate(lower(:q), lower(g.title)) > 0
          and locate(lower(:genre), lower(g.genre)) > 0
          and (:players = 0 or :players between g.minPlayers and g.maxPlayers)
          and (:minutes = 0 or g.minutes <= :minutes)
        """)
    List<Game> search(String q, String genre, int players, int minutes, Sort sort);
}

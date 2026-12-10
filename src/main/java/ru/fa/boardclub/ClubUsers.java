package ru.fa.boardclub;

import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

public interface ClubUsers extends JpaRepository<ClubUser, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select u from ClubUser u where u.role = :role order by u.id")
    List<ClubUser> lockAdministrators(Role role);

    Optional<ClubUser> findByLogin(String login);
    List<ClubUser> findAllByOrderByLogin();
    long countByRole(Role role);
}

package ru.fa.boardclub;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class Catalog {
    private final Games games;
    private final Meetings meetings;

    public Catalog(Games games, Meetings meetings) {
        this.games = games;
        this.meetings = meetings;
    }

    public Game get(long id) {
        return games.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }

    public List<Game> search(String q, String genre, Integer players, Integer minutes, String order) {
        if (players != null && (players < 1 || players > 100)
                || minutes != null && (minutes < 1 || minutes > 1440)) {
            throw new RuleViolation("Введите число игроков от 1 до 100 и время от 1 до 1440 минут.");
        }
        Sort sort = switch (order) {
            case "title-desc" -> Sort.by(Sort.Order.desc("title").ignoreCase());
            case "time" -> Sort.by("minutes");
            case "time-desc" -> Sort.by("minutes").descending();
            default -> Sort.by(Sort.Order.asc("title").ignoreCase());
        };
        return games.search(q.strip(), genre.strip(), players == null ? 0 : players,
                minutes == null ? 0 : minutes, sort.and(Sort.by("id")));
    }

    @Transactional
    public Game save(Long id, GameForm form) {
        if (form.maxPlayers() < form.minPlayers()) {
            throw new RuleViolation("Максимум игроков должен быть не меньше минимума.");
        }
        Game game = id == null ? new Game() : locked(id);
        games.findByTitleIgnoreCase(form.title().strip()).ifPresent(other -> {
            if (!other.getId().equals(id)) {
                throw new RuleViolation("Игра с таким названием уже есть.");
            }
        });
        game.update(form);
        return games.saveAndFlush(game);
    }

    @Transactional
    public void remove(long id) {
        Game game = locked(id);
        if (meetings.existsByGameId(id)) {
            throw new RuleViolation("Игра используется в расписании. Сначала измените или удалите связанные встречи.");
        }
        games.delete(game);
    }

    private Game locked(long id) {
        return games.lockById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}

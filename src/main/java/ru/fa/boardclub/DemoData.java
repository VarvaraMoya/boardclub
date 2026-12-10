package ru.fa.boardclub;

import java.time.*;
import org.springframework.boot.*;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("demo")
public class DemoData implements ApplicationRunner {
    private final ClubUsers users;
    private final Games games;
    private final Meetings meetings;
    private final Bookings bookings;
    private final PasswordEncoder encoder;
    private final Clock clock;

    public DemoData(ClubUsers users, Games games, Meetings meetings, Bookings bookings,
                    PasswordEncoder encoder, Clock clock) {
        this.users = users;
        this.games = games;
        this.meetings = meetings;
        this.bookings = bookings;
        this.encoder = encoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0 || games.count() > 0) return;
        String hash = encoder.encode("ClubDemo2026!");
        users.save(new ClubUser("admin", "Администратор клуба", hash, Role.ADMIN));
        users.save(new ClubUser("staff", "Ведущий встреч", hash, Role.STAFF));
        ClubUser member = users.save(new ClubUser("player", "Участник клуба", hash, Role.MEMBER));
        ClubUser guest = users.save(new ClubUser("guest", "Гость клуба", hash, Role.MEMBER));
        Game go = game("Го", "Стратегия", 2, 2, 60, "Партия для двух участников. Игра подходит для встреч, на которых ведущий разбирает решения за доской.");
        Game chess = game("Шахматы", "Стратегия", 2, 2, 45, "Клуб проводит учебные партии и встречи для свободной игры. Продолжительность указана для одного раунда.");
        Game domino = game("Домино", "Семейная", 2, 4, 30, "Короткая партия с костяшками. В расписании клуба встречаются одиночные и парные форматы.");
        game("Нарды", "Тактика", 2, 2, 35, "Парная игра с шашками и кубиками. Подходит для вводного занятия с ведущим.");
        game("Реверси", "Логическая", 2, 2, 25, "Игра на квадратной доске с двусторонними фишками. В клубе её предлагают для коротких встреч.");
        game("Шашки", "Логическая", 2, 2, 20, "Быстрые пары за одним столом. Указанное время используется при планировании клуба.");
        LocalDate today = LocalDate.now(clock);
        Meeting past = meeting(go, today.minusDays(2).atTime(19, 0), "Большой зал", 4);
        bookings.save(new Booking(past, member, past.getStartsAt().minusHours(24)));
        bookings.save(new Booking(past, guest, past.getStartsAt().minusHours(12)));
        Meeting evening = meeting(chess, today.plusDays(1).atTime(19, 0), "Зал 1", 8);
        bookings.save(new Booking(evening, guest, LocalDateTime.now(clock)));
        meeting(domino, today.plusDays(2).atTime(18, 30), "Малая гостиная", 4);
        meeting(go, today.plusDays(4).atTime(17, 0), "Большой зал", 6);
    }

    private Game game(String title, String genre, int min, int max, int minutes, String description) {
        Game game = new Game();
        game.update(new GameForm(title, genre, min, max, minutes, description));
        return games.save(game);
    }

    private Meeting meeting(Game game, LocalDateTime start, String room, int capacity) {
        Meeting meeting = new Meeting();
        meeting.update(game, new MeetingForm(game.getId(), start, room, capacity));
        return meetings.save(meeting);
    }
}

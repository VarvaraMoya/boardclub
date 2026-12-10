package ru.fa.boardclub;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class Accounts {
    private final ClubUsers users;
    private final PasswordEncoder encoder;

    public Accounts(ClubUsers users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    static String normalize(String login) {
        return login.strip().toLowerCase(Locale.ROOT);
    }

    @Transactional
    public ClubUser register(SignupForm form) {
        String login = normalize(form.login());
        if (login.equals("admin") || users.findByLogin(login).isPresent()) {
            throw new RuleViolation("Этот логин уже занят.");
        }
        if (form.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new RuleViolation("Пароль длиннее 72 байт. Сократите его.");
        }
        return users.saveAndFlush(new ClubUser(login, form.displayName().strip(),
                encoder.encode(form.password()), Role.MEMBER));
    }

    @Transactional
    public void changeRole(long id, Role role, String actorLogin) {
        users.lockAdministrators(Role.ADMIN);
        ClubUser actor = users.findByLogin(actorLogin).orElseThrow();
        if (actor.getRole() != Role.ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
        ClubUser target = users.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        if (actor.getId().equals(id) && role != Role.ADMIN) {
            throw new RuleViolation("Свою роль администратора изменить нельзя.");
        }
        target.changeRole(role);
    }
}

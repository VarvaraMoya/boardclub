package ru.fa.boardclub;

import java.nio.charset.StandardCharsets;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.*;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("!demo & !test")
class AdminSetup implements ApplicationRunner {
    private final ClubUsers users;
    private final PasswordEncoder encoder;
    private final String password;

    AdminSetup(ClubUsers users, PasswordEncoder encoder, @Value("${club.admin-password}") String password) {
        this.users = users;
        this.encoder = encoder;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (password.isBlank() || users.findByLogin("admin").isPresent()) return;
        if (password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72)
            throw new IllegalArgumentException("CLUB_ADMIN_PASSWORD: требуется минимум 8 символов и максимум 72 байта.");
        users.save(new ClubUser("admin", "Администратор клуба", encoder.encode(password), Role.ADMIN));
    }
}

package ru.fa.boardclub;

import jakarta.validation.constraints.*;

public record SignupForm(
    @NotBlank @Pattern(regexp = "[a-zA-Z0-9_.-]{3,32}",
        message = "Логин должен содержать от 3 до 32 латинских букв, цифр или знаков . _ -")
    String login,
    @NotBlank @Size(max = 80) String displayName,
    @NotBlank @Size(min = 8, max = 72, message = "Пароль должен содержать от 8 до 72 символов")
    String password
) {}

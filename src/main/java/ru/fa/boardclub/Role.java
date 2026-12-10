package ru.fa.boardclub;

public enum Role {
    MEMBER("Участник"), STAFF("Сотрудник"), ADMIN("Администратор");

    private final String title;

    Role(String title) { this.title = title; }

    public String getTitle() { return title; }
}

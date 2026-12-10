package ru.fa.boardclub;

import jakarta.persistence.*;

@Entity
@Table(name = "club_user")
public class ClubUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String login;
    private String displayName;
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    private Role role;

    protected ClubUser() {}

    ClubUser(String login, String displayName, String passwordHash, Role role) {
        this.login = login;
        this.displayName = displayName;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    void changeRole(Role role) { this.role = role; }

    public Long getId() { return id; }
    public String getLogin() { return login; }
    public String getDisplayName() { return displayName; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
}

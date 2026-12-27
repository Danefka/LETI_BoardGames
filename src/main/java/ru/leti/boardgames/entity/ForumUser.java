package ru.leti.boardgames.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.DynamicUpdate;
import ru.leti.boardgames.entity.enums.UserRole;
import ru.leti.boardgames.validation.DomainValues;

import java.time.Instant;

@Entity
@DynamicUpdate
@Table(name = "users")
public class ForumUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "username", nullable = false, unique = true, columnDefinition = "text")
    private String username;

    @Column(name = "email", nullable = false, unique = true, columnDefinition = "text")
    private String email;

    @Column(name = "password_hash", nullable = false, columnDefinition = "text")
    private String passwordHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private UserRole role = UserRole.USER;

    protected ForumUser() {
    }

    public ForumUser(String username, String email, String passwordHash) {
        this.username = DomainValues.requiredText(username, "username");
        this.email = DomainValues.requiredText(email, "email");
        this.passwordHash = DomainValues.requiredText(passwordHash, "passwordHash");
        this.createdAt = Instant.now();
    }

    public void updateProfile(String username, String email) {
        String newUsername = DomainValues.requiredText(username, "username");
        String newEmail = DomainValues.requiredText(email, "email");
        this.username = newUsername;
        this.email = newEmail;
    }

    public void changePasswordHash(String passwordHash) {
        this.passwordHash = DomainValues.requiredText(passwordHash, "passwordHash");
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void promoteToAdmin() {
        role = UserRole.ADMIN;
    }

    public UserRole getRole() {
        return role;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

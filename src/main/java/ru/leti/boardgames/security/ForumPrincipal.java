package ru.leti.boardgames.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.enums.UserRole;

import java.util.List;

public final class ForumPrincipal extends User {
    private final long userId;

    private final UserRole role;

    public ForumPrincipal(long userId, String email, String passwordHash) {
        this(userId, email, passwordHash, UserRole.USER);
    }

    public ForumPrincipal(ForumUser user, String passwordHash) {
        this(user.getId(), user.getEmail(), passwordHash, user.getRole());
    }

    private ForumPrincipal(long userId, String email, String passwordHash, UserRole role) {
        super(email, passwordHash, List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
        this.userId = userId;
        this.role = role;
    }

    public UserRole getRole() {
        return role;
    }

    public long getUserId() {
        return userId;
    }

    public void requireOwner(long ownerId) {
        if (userId != ownerId) {
            throw new AccessDeniedException("This operation belongs to another user");
        }
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof ForumPrincipal user && userId == user.userId;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(userId);
    }
}

package ru.leti.boardgames.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.enums.UserRole;

import java.util.Optional;

public interface ForumUserRepository extends JpaRepository<ForumUser, Long> {
    Optional<ForumUser> findByEmail(String email);

    boolean existsByRole(UserRole role);
}

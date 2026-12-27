package ru.leti.boardgames.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.dto.CreateUserRequest;
import ru.leti.boardgames.dto.UpdateUserRequest;
import ru.leti.boardgames.dto.UserResponse;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.enums.UserRole;
import ru.leti.boardgames.mapper.ForumUserMapper;
import ru.leti.boardgames.repository.ForumUserRepository;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Service
@Transactional
public class ForumUserService {
    private final ForumUserMapper userMapper;
    private final ForumUserRepository users;
    private final PasswordEncoder passwordEncoder;

    public ForumUserService(ForumUserRepository users, PasswordEncoder passwordEncoder,
                            ForumUserMapper userMapper) {
        this.userMapper = userMapper;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> list() {
        return users.findAll().stream().map(userMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public UserResponse get(long id) {
        return userMapper.toResponse(findUser(id));
    }

    public UserResponse create(CreateUserRequest request) {
        ForumUser user = new ForumUser(request.username(), request.email(), encodePassword(request.password()));
        return userMapper.toResponse(users.saveAndFlush(user));
    }

    public UserResponse promoteToAdmin(long id) {
        ForumUser user = findUser(id);
        user.promoteToAdmin();
        return userMapper.toResponse(user);
    }

    public void createInitialAdmin(CreateUserRequest request) {
        if (users.existsByRole(UserRole.ADMIN)) {
            return;
        }
        if (users.findByEmail(request.email()).isPresent()) {
            throw new IllegalStateException("Initial administrator email already belongs to a user");
        }
        ForumUser admin = new ForumUser(request.username(), request.email(), encodePassword(request.password()));
        admin.promoteToAdmin();
        users.saveAndFlush(admin);
    }

    public UserResponse update(long id, UpdateUserRequest request) {
        ForumUser user = findUser(id);
        user.updateProfile(request.username(), request.email());
        if (request.password() != null) {
            user.changePasswordHash(encodePassword(request.password()));
        }
        users.flush();
        return userMapper.toResponse(user);
    }

    public void delete(long id) {
        users.delete(findUser(id));
        users.flush();
    }

    private ForumUser findUser(long id) {
        return users.findById(id).orElseThrow(() -> new EntityNotFoundException("User not found: " + id));
    }

    private String encodePassword(String password) {
        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password must not be blank");
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Password must fit in 72 UTF-8 bytes");
        }
        return passwordEncoder.encode(password);
    }
}

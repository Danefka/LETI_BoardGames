package ru.leti.boardgames.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.leti.boardgames.dto.CreateUserRequest;
import ru.leti.boardgames.dto.UpdateUserRequest;
import ru.leti.boardgames.dto.UserResponse;
import ru.leti.boardgames.security.ForumPrincipal;
import ru.leti.boardgames.service.ForumUserService;

import java.net.URI;
import java.util.List;

@Tag(name = "Пользователи")
@RestController
@RequestMapping("/api/users")
public class ForumUserController {
    private final ForumUserService users;

    public ForumUserController(ForumUserService users) {
        this.users = users;
    }

    @GetMapping
    @Operation(summary = "Получить список участников клуба")
    public List<UserResponse> list() {
        return users.list();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Посмотреть профиль участника")
    public UserResponse get(@PathVariable long id) {
        return users.get(id);
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Зарегистрироваться в клубе")
    @SecurityRequirements
    @ApiResponse(responseCode = "201", description = "Пользователь создан", useReturnTypeSchema = true)
    public ResponseEntity<UserResponse> create(@Valid @RequestBody CreateUserRequest request) {
        UserResponse user = users.create(request);
        return ResponseEntity.created(URI.create("/api/users/" + user.id())).body(user);
    }

    @PutMapping("/{id}/admin")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Назначить пользователя администратором", description = "Требуется роль ADMIN.")
    public UserResponse promoteToAdmin(@PathVariable long id) {
        return users.promoteToAdmin(id);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Изменить свой профиль или пароль",
            description = "Укажите имя и email. Пропустите поле password, чтобы сохранить текущий пароль.")
    public UserResponse update(@PathVariable long id, @Valid @RequestBody UpdateUserRequest request,
                               @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(id);
        return users.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить свой профиль")
    @ApiResponse(responseCode = "204", description = "Запись удалена")
    public ResponseEntity<Void> delete(@PathVariable long id, @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(id);
        users.delete(id);
        return ResponseEntity.noContent().build();
    }
}

package ru.leti.boardgames.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import ru.leti.boardgames.dto.RegistrationRequest;
import ru.leti.boardgames.dto.RegistrationResponse;
import ru.leti.boardgames.security.ForumPrincipal;
import ru.leti.boardgames.service.ForumTopicService;

import java.net.URI;
import java.util.List;

@Tag(name = "Запись на встречи")
@RestController
@RequestMapping("/api/topics/{topicId}/registrations")
public class MeetingRegistrationController {
    private final ForumTopicService topics;

    public MeetingRegistrationController(ForumTopicService topics) {
        this.topics = topics;
    }

    @GetMapping
    @Operation(summary = "Посмотреть список участников встречи")
    public List<RegistrationResponse> list(@PathVariable long topicId) {
        return topics.registrations(topicId);
    }

    @GetMapping("/{userId}")
    @Operation(summary = "Проверить запись участника")
    public RegistrationResponse get(@PathVariable long topicId, @PathVariable long userId) {
        return topics.registration(topicId, userId);
    }

    @PostMapping
    @Operation(summary = "Записаться на встречу",
            description = "Укажите свой userId. Повторная запись или отсутствие свободных мест дают HTTP 409.")
    @ApiResponse(responseCode = "201", description = "Игрок записан на встречу", useReturnTypeSchema = true)
    public ResponseEntity<RegistrationResponse> create(@PathVariable long topicId,
                                                       @Valid @RequestBody RegistrationRequest request,
                                                       @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(request.userId());
        return created(topics.register(topicId, request.userId()));
    }

    @PutMapping("/{userId}")
    @Operation(summary = "Записаться или получить существующую запись",
            description = "При первой записи сервер возвращает 201, при повторном запросе — 200.")
    @ApiResponse(responseCode = "200", description = "Игрок уже записан", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "201", description = "Игрок записан на встречу", useReturnTypeSchema = true)
    public ResponseEntity<RegistrationResponse> put(@PathVariable long topicId, @PathVariable long userId,
                                                    @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(userId);
        var result = topics.ensureRegistered(topicId, userId);
        return result.created() ? created(result.registration()) : ResponseEntity.ok(result.registration());
    }

    @DeleteMapping("/{userId}")
    @Operation(summary = "Отказаться от участия во встрече")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long topicId, @PathVariable long userId,
                       @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(userId);
        topics.withdraw(topicId, userId);
    }

    private ResponseEntity<RegistrationResponse> created(RegistrationResponse entry) {
        URI uri = URI.create("/api/topics/" + entry.topicId() + "/registrations/" + entry.userId());
        return ResponseEntity.created(uri).body(entry);
    }
}

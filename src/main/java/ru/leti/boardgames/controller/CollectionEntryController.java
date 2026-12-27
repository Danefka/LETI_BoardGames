package ru.leti.boardgames.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.leti.boardgames.dto.CollectionEntryResponse;
import ru.leti.boardgames.dto.CreateCollectionEntryRequest;
import ru.leti.boardgames.dto.UpdateCollectionEntryRequest;
import ru.leti.boardgames.entity.enums.CollectionStatus;
import ru.leti.boardgames.security.ForumPrincipal;
import ru.leti.boardgames.service.CollectionEntryService;

import java.net.URI;
import java.util.List;

@Tag(name = "Коллекции игроков")
@RestController
@RequestMapping("/api/users/{userId}/collection")
public class CollectionEntryController {
    private final CollectionEntryService entries;

    public CollectionEntryController(CollectionEntryService entries) {
        this.entries = entries;
    }

    @GetMapping
    @Operation(summary = "Посмотреть коллекцию игрока с фильтром по статусу")
    public List<CollectionEntryResponse> list(@PathVariable long userId,
                                              @RequestParam(required = false) CollectionStatus status) {
        return entries.list(userId, status);
    }

    @GetMapping("/{gameId}")
    @Operation(summary = "Узнать статус игры в коллекции")
    public CollectionEntryResponse get(@PathVariable long userId, @PathVariable long gameId) {
        return entries.get(userId, gameId);
    }

    @PostMapping
    @Operation(summary = "Добавить игру в свою коллекцию")
    @ApiResponse(responseCode = "201", description = "Игра добавлена в коллекцию", useReturnTypeSchema = true)
    public ResponseEntity<CollectionEntryResponse> create(
            @PathVariable long userId, @Valid @RequestBody CreateCollectionEntryRequest request,
            @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(userId);
        CollectionEntryResponse entry = entries.create(userId, request);
        URI location = URI.create("/api/users/" + userId + "/collection/" + entry.gameId());
        return ResponseEntity.created(location).body(entry);
    }

    @PutMapping("/{gameId}")
    @Operation(summary = "Изменить статус игры в своей коллекции")
    public CollectionEntryResponse update(@PathVariable long userId, @PathVariable long gameId,
                                          @Valid @RequestBody UpdateCollectionEntryRequest request,
                                          @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(userId);
        return entries.update(userId, gameId, request.status());
    }

    @DeleteMapping("/{gameId}")
    @Operation(summary = "Убрать игру из своей коллекции")
    @ApiResponse(responseCode = "204", description = "Запись удалена")
    public ResponseEntity<Void> delete(@PathVariable long userId, @PathVariable long gameId,
                                       @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(userId);
        entries.delete(userId, gameId);
        return ResponseEntity.noContent().build();
    }
}

package ru.leti.boardgames.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ru.leti.boardgames.dto.BoardGameDto;
import ru.leti.boardgames.service.CatalogService;

import java.net.URI;
import java.util.List;

@Tag(name = "Игры", description = "Все операции доступны администраторам.")
@RestController
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/games")
public class BoardGameController {
    private final CatalogService catalog;

    public BoardGameController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    @Operation(summary = "Получить каталог или найти игру по части названия")
    public List<BoardGameDto.Response> list(@RequestParam(required = false) String title) {
        return catalog.listGames(title);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Открыть карточку игры")
    public BoardGameDto.Response get(@PathVariable long id) {
        return catalog.getGame(id);
    }

    @PostMapping
    @Operation(summary = "Добавить игру в каталог")
    @ApiResponse(responseCode = "201", description = "Игра добавлена в каталог", useReturnTypeSchema = true)
    public ResponseEntity<BoardGameDto.Response> create(@Valid @RequestBody BoardGameDto.Request request) {
        BoardGameDto.Response game = catalog.createGame(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}")
                .buildAndExpand(game.id()).toUri();
        return ResponseEntity.created(location).body(game);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Обновить игру, жанры, механики и издателей")
    public BoardGameDto.Response update(@PathVariable long id, @Valid @RequestBody BoardGameDto.Request request) {
        return catalog.updateGame(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить игру из каталога")
    @ApiResponse(responseCode = "204", description = "Запись удалена")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        catalog.deleteGame(id);
        return ResponseEntity.noContent().build();
    }
}

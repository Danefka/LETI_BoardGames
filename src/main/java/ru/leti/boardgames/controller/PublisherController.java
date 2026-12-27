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
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ru.leti.boardgames.dto.PublisherDto;
import ru.leti.boardgames.service.CatalogService;

import java.net.URI;
import java.util.List;

@Tag(name = "Издатели", description = "Все операции доступны администраторам.")
@RestController
@PreAuthorize("hasRole('ADMIN')")
@RequestMapping("/api/publishers")
public class PublisherController {
    private final CatalogService catalog;

    public PublisherController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @GetMapping
    @Operation(summary = "Получить список издателей")
    public List<PublisherDto.Response> list() {
        return catalog.listPublishers();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Найти издателя по идентификатору")
    public PublisherDto.Response get(@PathVariable long id) {
        return catalog.getPublisher(id);
    }

    @PostMapping
    @Operation(summary = "Добавить издателя")
    @ApiResponse(responseCode = "201", description = "Издатель добавлен", useReturnTypeSchema = true)
    public ResponseEntity<PublisherDto.Response> create(@Valid @RequestBody PublisherDto.Request request) {
        PublisherDto.Response publisher = catalog.createPublisher(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri().path("/{id}")
                .buildAndExpand(publisher.id()).toUri();
        return ResponseEntity.created(location).body(publisher);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Переименовать издателя")
    public PublisherDto.Response update(@PathVariable long id, @Valid @RequestBody PublisherDto.Request request) {
        return catalog.updatePublisher(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Удалить издателя")
    @ApiResponse(responseCode = "204", description = "Запись удалена")
    public ResponseEntity<Void> delete(@PathVariable long id) {
        catalog.deletePublisher(id);
        return ResponseEntity.noContent().build();
    }
}

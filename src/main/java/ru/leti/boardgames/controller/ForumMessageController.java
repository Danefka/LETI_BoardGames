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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ru.leti.boardgames.dto.CreateMessageRequest;
import ru.leti.boardgames.dto.MessageResponse;
import ru.leti.boardgames.dto.UpdateMessageRequest;
import ru.leti.boardgames.security.ForumPrincipal;
import ru.leti.boardgames.service.ForumContentService;

import java.net.URI;
import java.util.List;

@Tag(name = "Сообщения")
@RestController
@RequestMapping("/api/topics/{topicId}/messages")
public class ForumMessageController {
    private final ForumContentService content;

    public ForumMessageController(ForumContentService content) {
        this.content = content;
    }

    @GetMapping
    @Operation(summary = "Прочитать сообщения темы по порядку")
    public List<MessageResponse> list(@PathVariable long topicId) {
        return content.listMessages(topicId);
    }

    @GetMapping("/{messageId}")
    @Operation(summary = "Открыть сообщение в теме")
    public MessageResponse get(@PathVariable long topicId, @PathVariable long messageId) {
        return content.getMessage(topicId, messageId);
    }

    @PostMapping
    @Operation(summary = "Написать сообщение")
    @ApiResponse(responseCode = "201", description = "Сообщение опубликовано", useReturnTypeSchema = true)
    public ResponseEntity<MessageResponse> create(@PathVariable long topicId,
                                                  @Valid @RequestBody CreateMessageRequest request,
                                                  @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(request.authorId());
        MessageResponse result = content.createMessage(topicId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}").buildAndExpand(result.id()).toUri();
        return ResponseEntity.created(location).body(result);
    }

    @PutMapping("/{messageId}")
    @Operation(summary = "Изменить своё сообщение")
    public MessageResponse update(@PathVariable long topicId, @PathVariable long messageId,
                                  @Valid @RequestBody UpdateMessageRequest request,
                                  @AuthenticationPrincipal ForumPrincipal principal) {
        return content.updateMessage(topicId, messageId, principal.getUserId(), request);
    }

    @DeleteMapping("/{messageId}")
    @Operation(summary = "Удалить своё сообщение")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long topicId, @PathVariable long messageId,
                       @AuthenticationPrincipal ForumPrincipal principal) {
        content.deleteMessage(topicId, messageId, principal.getUserId());
    }
}

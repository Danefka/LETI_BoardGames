package ru.leti.boardgames.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import ru.leti.boardgames.dto.CreateTopicRequest;
import ru.leti.boardgames.dto.TopicResponse;
import ru.leti.boardgames.dto.UpdateTopicRequest;
import ru.leti.boardgames.security.ForumPrincipal;
import ru.leti.boardgames.service.ForumContentService;
import ru.leti.boardgames.service.ForumTopicService;

import java.net.URI;
import java.util.List;

@Tag(name = "Темы форума")
@RestController
@RequestMapping("/api/topics")
public class ForumTopicController {
    private final ForumContentService content;
    private final ForumTopicService actions;

    public ForumTopicController(ForumContentService content, ForumTopicService actions) {
        this.content = content;
        this.actions = actions;
    }

    @GetMapping
    @Operation(summary = "Посмотреть темы форума с фильтром по игре")
    public List<TopicResponse> list(@RequestParam(required = false) @Positive Long gameId) {
        return content.listTopics(gameId);
    }

    @GetMapping("/open-invitations")
    @Operation(summary = "Найти открытые приглашения по игре")
    public List<TopicResponse> openInvitations(@RequestParam @Positive long gameId) {
        return content.openInvitations(gameId);
    }

    @GetMapping("/{topicId}")
    @Operation(summary = "Открыть тему форума")
    public TopicResponse get(@PathVariable long topicId) {
        return content.getTopic(topicId);
    }

    @PostMapping
    @Operation(summary = "Создать обсуждение, вопрос или приглашение")
    @ApiResponse(responseCode = "201", description = "Тема создана", useReturnTypeSchema = true)
    public ResponseEntity<TopicResponse> create(@Valid @RequestBody CreateTopicRequest request,
                                                @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(request.authorId());
        TopicResponse result = content.createTopic(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{id}").buildAndExpand(result.id()).toUri();
        return ResponseEntity.created(location).body(result);
    }

    @PutMapping("/{topicId}")
    @Operation(summary = "Изменить свою тему или параметры встречи")
    public TopicResponse update(@PathVariable long topicId, @Valid @RequestBody UpdateTopicRequest request,
                                @AuthenticationPrincipal ForumPrincipal principal) {
        return content.updateTopic(topicId, principal.getUserId(), request);
    }

    @DeleteMapping("/{topicId}")
    @Operation(summary = "Удалить свою тему вместе с сообщениями и записями")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long topicId, @AuthenticationPrincipal ForumPrincipal principal) {
        content.deleteTopic(topicId, principal.getUserId());
    }

    @PutMapping("/{topicId}/accepted-answer/{messageId}")
    @Operation(summary = "Отметить сообщение как ответ на вопрос")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void acceptAnswer(@PathVariable long topicId, @PathVariable long messageId,
                             @RequestParam @Positive long actorId, @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(actorId);
        actions.acceptAnswer(topicId, actorId, messageId);
    }

    @PostMapping("/{topicId}/cancel")
    @Operation(summary = "Отменить игровую встречу")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancelMeeting(@PathVariable long topicId, @RequestParam @Positive long actorId,
                              @AuthenticationPrincipal ForumPrincipal principal) {
        principal.requireOwner(actorId);
        actions.cancelMeeting(topicId, actorId);
    }
}

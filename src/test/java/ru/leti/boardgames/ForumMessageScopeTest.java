package ru.leti.boardgames;

import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.dto.CreateMessageRequest;
import ru.leti.boardgames.dto.UpdateMessageRequest;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.ForumTopic;
import ru.leti.boardgames.entity.ForumUser;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Transactional
class ForumMessageScopeTest extends BaseTest {

    @Test
    void anotherTopicCannotEditOrRemoveAnAnswerAndDeletingItFromItsOwnTopicClearsIt() {
        BoardGame game = games.save(new BoardGame("Azul", "Tile drafting", 2, 4));
        ForumUser author = users.save(new ForumUser("scope_author", "scope@example.test", "hash"));
        Instant now = Instant.now().minusSeconds(10);
        long questionId = topics.save(ForumTopic.question(game, author, "Scoring", "How do points work?", now)).getId();
        long otherId = topics.save(ForumTopic.discussion(game, author, "Open tables", "Join us", now)).getId();
        long messageId = contentService.createMessage(questionId, new CreateMessageRequest(author.getId(), "Count tiles")).id();
        topicService.acceptAnswer(questionId, author.getId(), messageId);

        assertThatThrownBy(() -> contentService.updateMessage(otherId, messageId, author.getId(), new UpdateMessageRequest("Wrong topic")))
                .isInstanceOf(EntityNotFoundException.class);
        assertThatThrownBy(() -> contentService.deleteMessage(otherId, messageId, author.getId()))
                .isInstanceOf(EntityNotFoundException.class);
        var answer = contentService.getMessage(questionId, messageId);
        assertThat(answer.body()).isEqualTo("Count tiles");
        assertThat(answer.accepted()).isTrue();

        contentService.deleteMessage(questionId, messageId, author.getId());
        entityManager.flush();
        entityManager.clear();

        assertThat(contentService.listMessages(questionId)).isEmpty();
        assertThatThrownBy(() -> contentService.getMessage(questionId, messageId))
                .isInstanceOf(EntityNotFoundException.class);
    }
}

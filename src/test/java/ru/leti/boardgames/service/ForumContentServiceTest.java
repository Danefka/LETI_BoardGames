package ru.leti.boardgames.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.leti.boardgames.dto.UpdateMessageRequest;
import ru.leti.boardgames.dto.UpdateTopicRequest;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.ForumMessage;
import ru.leti.boardgames.entity.ForumTopic;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.mapper.ForumMessageMapper;
import ru.leti.boardgames.mapper.ForumTopicMapper;
import ru.leti.boardgames.repository.BoardGameRepository;
import ru.leti.boardgames.repository.ForumMessageRepository;
import ru.leti.boardgames.repository.ForumTopicRepository;
import ru.leti.boardgames.repository.ForumUserRepository;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.springframework.test.util.ReflectionTestUtils.setField;

@ExtendWith(MockitoExtension.class)
class ForumContentServiceTest {
    @Mock private ForumTopicRepository topics;
    @Mock private ForumMessageRepository messages;
    @Mock private ForumUserRepository users;
    @Mock private BoardGameRepository games;
    @Spy private ForumTopicMapper topicMapper = Mappers.getMapper(ForumTopicMapper.class);
    @Spy private ForumMessageMapper messageMapper = Mappers.getMapper(ForumMessageMapper.class);
    @InjectMocks private ForumContentService service;

    private final BoardGame game = new BoardGame("Azul", null, 2, 4);
    private final ForumUser host = new ForumUser("host", "host@example.test", "hash");

    @Test
    void movingAMeetingPreservesItsScheduledTimeAndCapacity() {
        Instant now = Instant.now();
        Instant startsAt = now.plusSeconds(7200);
        ForumTopic topic = ForumTopic.invitation(game, host, "Azul", "Join us", now, startsAt, "Hall A", 4);
        setField(topic, "id", 7L);
        setField(host, "id", 2L);
        setField(game, "id", 5L);
        when(topics.findByIdForUpdate(7L)).thenReturn(Optional.of(topic));

        var update = new UpdateTopicRequest("Azul", "New room", null, "Hall B", null);
        var result = service.updateTopic(7L, 2L, update);

        assertThat(result.location()).isEqualTo("Hall B");
        assertThat(result.body()).isEqualTo("New room");
        assertThat(result.startsAt()).isEqualTo(startsAt);
        assertThat(result.capacity()).isEqualTo(4);
        assertThat(result.availableSeats()).isEqualTo(3);
    }

    @Test
    void addingMeetingDetailsToAQuestionIsRejectedBeforeItsTextChanges() {
        ForumTopic topic = ForumTopic.question(game, host, "Scoring", "How are rows scored?", Instant.now());
        setField(host, "id", 2L);
        when(topics.findByIdForUpdate(7L)).thenReturn(Optional.of(topic));

        var update = new UpdateTopicRequest("New title", "New body", null, "Hall B", null);
        assertThatThrownBy(() -> service.updateTopic(7L, 2L, update)).isInstanceOf(IllegalArgumentException.class);

        assertThat(topic.getTitle()).isEqualTo("Scoring");
        assertThat(topic.getBody()).isEqualTo("How are rows scored?");
    }

    @Test
    void owningTheTopicDoesNotGrantPermissionToEditAnotherPlayersReply() {
        Instant now = Instant.now();
        ForumTopic topic = ForumTopic.question(game, host, "Scoring", "How are rows scored?", now);
        ForumUser guest = new ForumUser("guest", "guest@example.test", "hash");
        setField(host, "id", 2L);
        setField(guest, "id", 4L);
        ForumMessage reply = topic.addMessage(guest, "Count adjacent tiles", now);
        when(topics.findByIdForUpdate(7L)).thenReturn(Optional.of(topic));
        when(messages.findByIdAndTopicId(9L, 7L)).thenReturn(Optional.of(reply));

        var update = new UpdateMessageRequest("Different rules");
        assertThatThrownBy(() -> service.updateMessage(7L, 9L, host.getId(), update))
                .isInstanceOf(SecurityException.class);
        assertThat(reply.getBody()).isEqualTo("Count adjacent tiles");
    }
}

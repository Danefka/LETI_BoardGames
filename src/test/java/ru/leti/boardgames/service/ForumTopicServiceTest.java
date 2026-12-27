package ru.leti.boardgames.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.ForumMessage;
import ru.leti.boardgames.entity.ForumTopic;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.MeetingRegistration;
import ru.leti.boardgames.entity.key.MeetingRegistrationId;
import ru.leti.boardgames.mapper.MeetingRegistrationMapper;
import ru.leti.boardgames.repository.ForumMessageRepository;
import ru.leti.boardgames.repository.ForumTopicRepository;
import ru.leti.boardgames.repository.ForumUserRepository;
import ru.leti.boardgames.repository.MeetingRegistrationRepository;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;
import static org.springframework.test.util.ReflectionTestUtils.setField;

@ExtendWith(MockitoExtension.class)
class ForumTopicServiceTest {
    @Mock private ForumTopicRepository topics;
    @Mock private ForumUserRepository users;
    @Mock private ForumMessageRepository messages;
    @Mock private MeetingRegistrationRepository registrations;
    @Spy private MeetingRegistrationMapper registrationMapper = Mappers.getMapper(MeetingRegistrationMapper.class);
    @InjectMocks private ForumTopicService service;

    private final BoardGame game = new BoardGame("Azul", null, 2, 4);
    private final ForumUser host = new ForumUser("host", "host@example.test", "hash");
    private final ForumUser guest = new ForumUser("guest", "guest@example.test", "hash");

    @Test
    void repeatingARegistrationReturnsTheOriginalEntryEvenWhenTheMeetingIsFull() {
        Instant now = Instant.now();
        ForumTopic meeting = ForumTopic.invitation(game, host, "Azul evening", "Two players", now,
                now.plusSeconds(7200), "Club", 2);
        setField(meeting, "id", 7L);
        setField(guest, "id", 3L);
        when(topics.findByIdForUpdate(7L)).thenReturn(Optional.of(meeting));
        when(users.findById(3L)).thenReturn(Optional.of(guest));
        var key = new MeetingRegistrationId(7L, 3L);
        when(registrations.findById(key)).thenReturn(Optional.empty());

        var first = service.ensureRegistered(7L, 3L);
        assertThat(first.created()).isTrue();
        assertThat(first.registration().userId()).isEqualTo(3L);
        assertThat(first.registration().topicId()).isEqualTo(7L);
        assertThat(meeting.getAvailableSeats()).isZero();

        MeetingRegistration saved = meeting.getRegistrations().stream()
                .filter(entry -> entry.getUser() == guest).findFirst().orElseThrow();
        when(registrations.findById(key)).thenReturn(Optional.of(saved));
        var retry = service.ensureRegistered(7L, 3L);

        assertThat(retry.created()).isFalse();
        assertThat(retry.registration()).isEqualTo(first.registration());
        assertThat(meeting.getRegistrations()).hasSize(2);
    }

    @Test
    void cancellingAMeetingPreventsNewRegistrations() {
        Instant now = Instant.now();
        ForumTopic meeting = ForumTopic.invitation(game, host, "Azul evening", "Two players", now,
                now.plusSeconds(7200), "Club", 2);
        when(topics.findByIdForUpdate(7L)).thenReturn(Optional.of(meeting));
        when(users.findById(2L)).thenReturn(Optional.of(host));
        when(users.findById(3L)).thenReturn(Optional.of(guest));

        service.cancelMeeting(7L, 2L);

        assertThatThrownBy(() -> service.register(7L, 3L)).isInstanceOf(IllegalStateException.class);
        assertThat(meeting.getRegistrations()).extracting(MeetingRegistration::getUser).containsExactly(host);
        assertThat(meeting.getAvailableSeats()).isZero();
    }

    @Test
    void choosingAnotherAnswerReplacesThePreviouslyAcceptedOne() {
        Instant now = Instant.now();
        ForumTopic question = ForumTopic.question(game, host, "End of round", "When do we score?", now);
        ForumMessage first = question.addMessage(guest, "Immediately", now);
        ForumMessage second = question.addMessage(guest, "After the round ends", now);
        when(topics.findByIdForUpdate(7L)).thenReturn(Optional.of(question));
        when(users.findById(2L)).thenReturn(Optional.of(host));
        when(messages.findByIdAndTopicId(10L, 7L)).thenReturn(Optional.of(first));
        when(messages.findByIdAndTopicId(11L, 7L)).thenReturn(Optional.of(second));

        service.acceptAnswer(7L, 2L, 10L);
        assertThat(first.isAccepted()).isTrue();
        service.acceptAnswer(7L, 2L, 11L);
        assertThat(first.isAccepted()).isFalse();
        assertThat(second.isAccepted()).isTrue();
    }
}

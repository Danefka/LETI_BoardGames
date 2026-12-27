package ru.leti.boardgames.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.dto.RegistrationResponse;
import ru.leti.boardgames.entity.ForumMessage;
import ru.leti.boardgames.entity.ForumTopic;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.MeetingRegistration;
import ru.leti.boardgames.entity.enums.TopicType;
import ru.leti.boardgames.entity.key.MeetingRegistrationId;
import ru.leti.boardgames.mapper.MeetingRegistrationMapper;
import ru.leti.boardgames.repository.ForumMessageRepository;
import ru.leti.boardgames.repository.ForumTopicRepository;
import ru.leti.boardgames.repository.ForumUserRepository;
import ru.leti.boardgames.repository.MeetingRegistrationRepository;

import java.time.Instant;
import java.util.List;

@Service
@Transactional
public class ForumTopicService {
    private final MeetingRegistrationMapper registrationMapper;
    private final ForumTopicRepository topics;
    private final ForumUserRepository users;
    private final ForumMessageRepository messages;
    private final MeetingRegistrationRepository registrations;

    public ForumTopicService(ForumTopicRepository topics, ForumUserRepository users,
                             ForumMessageRepository messages, MeetingRegistrationRepository registrations,
                             MeetingRegistrationMapper registrationMapper) {
        this.registrationMapper = registrationMapper;
        this.topics = topics;
        this.users = users;
        this.messages = messages;
        this.registrations = registrations;
    }

    @Transactional(readOnly = true)
    public List<RegistrationResponse> registrations(long topicId) {
        ForumTopic topic = topics.findById(topicId)
                .orElseThrow(() -> new EntityNotFoundException("Topic not found: " + topicId));
        if (topic.getType() != TopicType.INVITATION) {
            throw new IllegalStateException("Only an invitation has a guest list");
        }
        return topic.getRegistrations().stream().map(registrationMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public RegistrationResponse registration(long topicId, long userId) {
        return registrationMapper.toResponse(requireRegistration(topicId, userId));
    }

    public RegistrationResponse register(long topicId, long userId) {
        ForumTopic topic = lockTopic(topicId);
        return registrationMapper.toResponse(topic.register(requireUser(userId), Instant.now()));
    }

    public record RegistrationResult(RegistrationResponse registration, boolean created) {}

    public RegistrationResult ensureRegistered(long topicId, long userId) {
        ForumTopic topic = lockTopic(topicId);
        var existing = registrations.findById(new MeetingRegistrationId(topicId, userId));
        if (existing.isPresent()) {
            return new RegistrationResult(registrationMapper.toResponse(existing.get()), false);
        }
        MeetingRegistration entry = topic.register(requireUser(userId), Instant.now());
        return new RegistrationResult(registrationMapper.toResponse(entry), true);
    }

    public void withdraw(long topicId, long userId) {
        ForumTopic topic = lockTopic(topicId);
        topic.withdraw(requireRegistration(topicId, userId).getUser(), Instant.now());
    }

    public void cancelMeeting(long topicId, long actorId) {
        ForumTopic topic = lockTopic(topicId);
        topic.cancelMeeting(requireUser(actorId), Instant.now());
    }

    public void acceptAnswer(long topicId, long actorId, long messageId) {
        ForumTopic topic = lockTopic(topicId);
        ForumMessage answer = messages.findByIdAndTopicId(messageId, topicId)
                .orElseThrow(() -> new EntityNotFoundException("Message not found in topic: " + messageId));
        topic.acceptAnswer(requireUser(actorId), answer);
    }

    private MeetingRegistration requireRegistration(long topicId, long userId) {
        return registrations.findById(new MeetingRegistrationId(topicId, userId))
                .orElseThrow(() -> new EntityNotFoundException("Registration not found for topic " + topicId
                        + " and user " + userId));
    }

    private ForumUser requireUser(long userId) {
        return users.findById(userId).orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));
    }

    private ForumTopic lockTopic(long topicId) {
        return topics.findByIdForUpdate(topicId)
                .orElseThrow(() -> new EntityNotFoundException("Topic not found: " + topicId));
    }
}

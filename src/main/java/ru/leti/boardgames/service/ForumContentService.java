package ru.leti.boardgames.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.dto.CreateMessageRequest;
import ru.leti.boardgames.dto.CreateTopicRequest;
import ru.leti.boardgames.dto.MessageResponse;
import ru.leti.boardgames.dto.TopicResponse;
import ru.leti.boardgames.dto.UpdateMessageRequest;
import ru.leti.boardgames.dto.UpdateTopicRequest;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.ForumMessage;
import ru.leti.boardgames.entity.ForumTopic;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.enums.TopicType;
import ru.leti.boardgames.mapper.ForumMessageMapper;
import ru.leti.boardgames.mapper.ForumTopicMapper;
import ru.leti.boardgames.repository.BoardGameRepository;
import ru.leti.boardgames.repository.ForumMessageRepository;
import ru.leti.boardgames.repository.ForumTopicRepository;
import ru.leti.boardgames.repository.ForumUserRepository;

import java.time.Instant;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class ForumContentService {
    private final ForumTopicMapper topicMapper;
    private final ForumMessageMapper messageMapper;
    private final ForumTopicRepository topics;
    private final ForumMessageRepository messages;
    private final ForumUserRepository users;
    private final BoardGameRepository games;

    public ForumContentService(ForumTopicRepository topics, ForumMessageRepository messages,
                              ForumUserRepository users, BoardGameRepository games,
                               ForumTopicMapper topicMapper, ForumMessageMapper messageMapper) {
        this.topicMapper = topicMapper;
        this.messageMapper = messageMapper;
        this.topics = topics;
        this.messages = messages;
        this.users = users;
        this.games = games;
    }

    public List<TopicResponse> listTopics(Long gameId) {
        List<ForumTopic> result = gameId == null
                ? topics.findAll(Sort.by(Sort.Direction.DESC, "createdAt", "id"))
                : topics.findByGameIdOrderByCreatedAtDescIdDesc(gameId);
        return result.stream().map(topicMapper::toResponse).toList();
    }

    public TopicResponse getTopic(long topicId) {
        return topics.findById(topicId).map(topicMapper::toResponse)
                .orElseThrow(() -> topicNotFound(topicId));
    }

    public List<TopicResponse> openInvitations(long gameId) {
        return topics.findOpenInvitations(gameId, Instant.now()).stream()
                .map(topicMapper::toResponse).toList();
    }

    @Transactional
    public TopicResponse createTopic(CreateTopicRequest request) {
        BoardGame game = games.findById(request.gameId())
                .orElseThrow(() -> new EntityNotFoundException("Game not found: " + request.gameId()));
        ForumUser author = findUser(request.authorId());
        Instant now = Instant.now();
        ForumTopic topic = switch (request.type()) {
            case DISCUSSION -> ForumTopic.discussion(game, author, request.title(), request.body(), now);
            case QUESTION -> ForumTopic.question(game, author, request.title(), request.body(), now);
            case INVITATION -> ForumTopic.invitation(game, author, request.title(), request.body(), now,
                    request.startsAt(), request.location(), request.capacity());
        };
        return topicMapper.toResponse(topics.save(topic));
    }

    @Transactional
    public TopicResponse updateTopic(long topicId, long actorId, UpdateTopicRequest request) {
        ForumTopic topic = lockTopic(topicId);
        requireAuthor(topic.getAuthor(), actorId);
        if (request.startsAt() != null || request.location() != null || request.capacity() != null) {
            if (topic.getType() != TopicType.INVITATION) {
                throw new IllegalArgumentException("Meeting details apply only to invitations");
            }
            topic.updateMeetingDetails(
                    request.startsAt() != null ? request.startsAt() : topic.getStartsAt(),
                    request.location() != null ? request.location() : topic.getLocation(),
                    request.capacity() != null ? request.capacity() : topic.getCapacity(),
                    Instant.now());
        }
        topic.editContent(request.title(), request.body());
        return topicMapper.toResponse(topic);
    }

    @Transactional
    public void deleteTopic(long topicId, long actorId) {
        ForumTopic topic = lockTopic(topicId);
        requireAuthor(topic.getAuthor(), actorId);
        topics.delete(topic);
    }

    public List<MessageResponse> listMessages(long topicId) {
        if (!topics.existsById(topicId)) {
            throw topicNotFound(topicId);
        }
        return messages.findByTopicIdOrderByCreatedAtAscIdAsc(topicId).stream()
                .map(messageMapper::toResponse).toList();
    }

    public MessageResponse getMessage(long topicId, long messageId) {
        return messageMapper.toResponse(findMessage(topicId, messageId));
    }

    @Transactional
    public MessageResponse createMessage(long topicId, CreateMessageRequest request) {
        ForumTopic topic = lockTopic(topicId);
        ForumMessage message = topic.addMessage(findUser(request.authorId()), request.body(), Instant.now());
        return messageMapper.toResponse(messages.save(message));
    }

    @Transactional
    public MessageResponse updateMessage(long topicId, long messageId, long actorId, UpdateMessageRequest request) {
        lockTopic(topicId);
        ForumMessage message = findMessage(topicId, messageId);
        requireAuthor(message.getAuthor(), actorId);
        message.editBody(request.body());
        return messageMapper.toResponse(message);
    }

    @Transactional
    public void deleteMessage(long topicId, long messageId, long actorId) {
        ForumTopic topic = lockTopic(topicId);
        ForumMessage message = findMessage(topicId, messageId);
        requireAuthor(message.getAuthor(), actorId);
        topic.removeMessage(messageId);
    }

    private void requireAuthor(ForumUser author, long actorId) {
        if (author.getId() != actorId) {
            throw new SecurityException("Only the author can modify this content");
        }
    }

    private ForumUser findUser(long userId) {
        return users.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + userId));
    }

    private ForumMessage findMessage(long topicId, long messageId) {
        return messages.findByIdAndTopicId(messageId, topicId)
                .orElseThrow(() -> messageNotFound(topicId, messageId));
    }

    private ForumTopic lockTopic(long topicId) {
        return topics.findByIdForUpdate(topicId).orElseThrow(() -> topicNotFound(topicId));
    }

    private EntityNotFoundException topicNotFound(long topicId) {
        return new EntityNotFoundException("Topic not found: " + topicId);
    }

    private EntityNotFoundException messageNotFound(long topicId, long messageId) {
        return new EntityNotFoundException("Message " + messageId + " not found in topic " + topicId);
    }
}

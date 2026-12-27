package ru.leti.boardgames.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.leti.boardgames.entity.ForumMessage;

import java.util.List;
import java.util.Optional;

public interface ForumMessageRepository extends JpaRepository<ForumMessage, Long> {
    List<ForumMessage> findByTopicIdOrderByCreatedAtAscIdAsc(long topicId);

    Optional<ForumMessage> findByIdAndTopicId(long id, long topicId);
}

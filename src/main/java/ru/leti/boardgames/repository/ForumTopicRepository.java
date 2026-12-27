package ru.leti.boardgames.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.leti.boardgames.entity.ForumTopic;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface ForumTopicRepository extends JpaRepository<ForumTopic, Long> {
    List<ForumTopic> findByGameIdOrderByCreatedAtDescIdDesc(long gameId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from ForumTopic t where t.id = :id")
    Optional<ForumTopic> findByIdForUpdate(@Param("id") long id);

    @Query("""
            select t from ForumTopic t
            where t.game.id = :gameId
              and t.type = ru.leti.boardgames.entity.enums.TopicType.INVITATION
              and t.meetingStatus = ru.leti.boardgames.entity.enums.MeetingStatus.SCHEDULED
              and t.startsAt > :after
              and size(t.registrations) < t.capacity
            order by t.startsAt, t.id
            """)
    List<ForumTopic> findOpenInvitations(@Param("gameId") long gameId, @Param("after") Instant after);
}

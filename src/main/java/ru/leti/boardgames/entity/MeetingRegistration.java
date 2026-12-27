package ru.leti.boardgames.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import ru.leti.boardgames.entity.key.MeetingRegistrationId;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "meeting_registrations")
@IdClass(MeetingRegistrationId.class)
public class MeetingRegistration {
    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id", nullable = false)
    private ForumTopic topic;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private ForumUser user;

    @Column(name = "registered_at", nullable = false)
    private Instant registeredAt;

    protected MeetingRegistration() {
    }

    MeetingRegistration(ForumTopic topic, ForumUser user, Instant registeredAt) {
        this.topic = Objects.requireNonNull(topic, "topic");
        this.user = Objects.requireNonNull(user, "user");
        this.registeredAt = Objects.requireNonNull(registeredAt, "registeredAt");
    }

    public ForumTopic getTopic() { return topic; }
    public ForumUser getUser() { return user; }
    public Instant getRegisteredAt() { return registeredAt; }
}

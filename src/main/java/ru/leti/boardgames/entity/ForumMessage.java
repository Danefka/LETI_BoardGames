package ru.leti.boardgames.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import ru.leti.boardgames.validation.DomainValues;

import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "messages")
public class ForumMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "topic_id", nullable = false)
    private ForumTopic topic;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private ForumUser author;

    @Column(name = "body", nullable = false, columnDefinition = "text")
    private String body;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "is_accepted", nullable = false)
    private boolean accepted;

    protected ForumMessage() {
    }

    ForumMessage(ForumTopic topic, ForumUser author, String body, Instant createdAt) {
        this.topic = Objects.requireNonNull(topic, "topic");
        this.author = Objects.requireNonNull(author, "author");
        this.body = DomainValues.requiredText(body, "body");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    void setAccepted(boolean accepted) {
        this.accepted = accepted;
    }

    public void editBody(String body) {
        this.body = DomainValues.requiredText(body, "body");
    }

    public Long getId() { return id; }
    public ForumTopic getTopic() { return topic; }
    public ForumUser getAuthor() { return author; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
    public boolean isAccepted() { return accepted; }
}

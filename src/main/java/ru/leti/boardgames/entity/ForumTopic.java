package ru.leti.boardgames.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import ru.leti.boardgames.converter.MeetingStatusConverter;
import ru.leti.boardgames.converter.TopicTypeConverter;
import ru.leti.boardgames.entity.enums.MeetingStatus;
import ru.leti.boardgames.entity.enums.TopicType;
import ru.leti.boardgames.validation.DomainValues;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Entity
@Table(name = "topics")
public class ForumTopic {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_id", nullable = false)
    private BoardGame game;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private ForumUser author;

    @Convert(converter = TopicTypeConverter.class)
    @Column(name = "type", nullable = false, columnDefinition = "text")
    private TopicType type;

    @Column(name = "title", nullable = false, columnDefinition = "text")
    private String title;

    @Column(name = "body", nullable = false, columnDefinition = "text")
    private String body;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "starts_at")
    private Instant startsAt;

    @Column(name = "location", columnDefinition = "text")
    private String location;

    @Column(name = "capacity")
    private Integer capacity;

    @Convert(converter = MeetingStatusConverter.class)
    @Column(name = "meeting_status", columnDefinition = "text")
    private MeetingStatus meetingStatus;

    @OneToMany(mappedBy = "topic", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt ASC, id ASC")
    private List<ForumMessage> messages = new ArrayList<>();

    @OneToMany(mappedBy = "topic", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("registeredAt ASC, user.id ASC")
    private List<MeetingRegistration> registrations = new ArrayList<>();

    protected ForumTopic() {
    }

    private ForumTopic(TopicType type, BoardGame game, ForumUser author, String title,
                      String body, Instant createdAt) {
        this.type = type;
        this.game = Objects.requireNonNull(game, "game");
        this.author = Objects.requireNonNull(author, "author");
        this.title = DomainValues.requiredText(title, "title");
        this.body = DomainValues.requiredText(body, "body");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
    }

    public static ForumTopic discussion(BoardGame game, ForumUser author, String title,
                                       String body, Instant createdAt) {
        return new ForumTopic(TopicType.DISCUSSION, game, author, title, body, createdAt);
    }

    public static ForumTopic question(BoardGame game, ForumUser author, String title,
                                     String body, Instant createdAt) {
        return new ForumTopic(TopicType.QUESTION, game, author, title, body, createdAt);
    }

    public static ForumTopic invitation(BoardGame game, ForumUser author, String title,
                                       String body, Instant createdAt, Instant startsAt,
                                       String location, int capacity) {
        ForumTopic topic = new ForumTopic(TopicType.INVITATION, game, author, title, body, createdAt);
        if (!Objects.requireNonNull(startsAt, "startsAt").isAfter(createdAt)) {
            throw new IllegalArgumentException("Meeting must start after the invitation is created");
        }
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must include at least the organizer");
        }
        topic.startsAt = startsAt;
        topic.location = DomainValues.requiredText(location, "location");
        topic.capacity = capacity;
        topic.meetingStatus = MeetingStatus.SCHEDULED;
        topic.register(author, createdAt);
        return topic;
    }

    public void editContent(String title, String body) {
        String newTitle = DomainValues.requiredText(title, "title");
        String newBody = DomainValues.requiredText(body, "body");
        this.title = newTitle;
        this.body = newBody;
    }

    public void updateMeetingDetails(Instant startsAt, String location, int capacity, Instant now) {
        requireOpenMeeting(now);
        if (!startsAt.isAfter(now)) {
            throw new IllegalArgumentException("Meeting must start in the future");
        }
        if (capacity < registrations.size()) {
            throw new IllegalStateException("Capacity cannot be lower than the number of registered players");
        }
        this.location = DomainValues.requiredText(location, "location");
        this.capacity = capacity;
        this.startsAt = startsAt;
    }

    public ForumMessage addMessage(ForumUser author, String body, Instant postedAt) {
        requireTimeAtOrAfterCreation(postedAt);
        ForumMessage message = new ForumMessage(this, author, body, postedAt);
        messages.add(message);
        return message;
    }

    public boolean removeMessage(long messageId) {
        return messages.removeIf(message -> Objects.equals(message.getId(), messageId));
    }

    public void acceptAnswer(ForumUser actor, ForumMessage answer) {
        if (type != TopicType.QUESTION) {
            throw new IllegalStateException("Only a question can have an accepted answer");
        }
        requireAuthor(actor);
        Objects.requireNonNull(answer, "answer");
        ForumMessage selected = messages.stream()
                .filter(message -> message == answer
                        || (message.getId() != null && message.getId().equals(answer.getId())))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Answer must belong to this question"));
        for (ForumMessage message : messages) {
            message.setAccepted(message == selected);
        }
    }

    public MeetingRegistration register(ForumUser user, Instant now) {
        Objects.requireNonNull(user, "user");
        requireOpenMeeting(now);
        if (registrations.stream().anyMatch(entry -> sameUser(entry.getUser(), user))) {
            throw new IllegalStateException("User is already registered");
        }
        if (getAvailableSeats() == 0) {
            throw new IllegalStateException("Meeting is full");
        }
        MeetingRegistration registration = new MeetingRegistration(this, user, now);
        registrations.add(registration);
        return registration;
    }

    public void withdraw(ForumUser user, Instant now) {
        Objects.requireNonNull(user, "user");
        requireOpenMeeting(now);
        if (sameUser(author, user)) {
            throw new IllegalStateException("The organizer can cancel the meeting");
        }
        if (!registrations.removeIf(entry -> sameUser(entry.getUser(), user))) {
            throw new IllegalStateException("User is not registered");
        }
    }

    public void cancelMeeting(ForumUser actor, Instant now) {
        requireAuthor(actor);
        requireOpenMeeting(now);
        meetingStatus = MeetingStatus.CANCELLED;
    }

    public int getAvailableSeats() {
        requireInvitation();
        return meetingStatus == MeetingStatus.CANCELLED ? 0 : capacity - registrations.size();
    }

    private void requireInvitation() {
        if (type != TopicType.INVITATION) {
            throw new IllegalStateException("Only an invitation has a meeting");
        }
    }

    private void requireOpenMeeting(Instant now) {
        requireInvitation();
        requireTimeAtOrAfterCreation(now);
        if (meetingStatus != MeetingStatus.SCHEDULED || !now.isBefore(startsAt)) {
            throw new IllegalStateException("Meeting is cancelled or has already started");
        }
    }

    private void requireTimeAtOrAfterCreation(Instant time) {
        if (Objects.requireNonNull(time, "time").isBefore(createdAt)) {
            throw new IllegalArgumentException("Time must be at or after topic creation");
        }
    }

    private void requireAuthor(ForumUser actor) {
        Objects.requireNonNull(actor, "actor");
        if (!sameUser(author, actor)) {
            throw new SecurityException("Only the author of the topic can perform this action");
        }
    }

    private static boolean sameUser(ForumUser left, ForumUser right) {
        return left == right || (left.getId() != null && left.getId().equals(right.getId()));
    }

    public Long getId() { return id; }
    public BoardGame getGame() { return game; }
    public ForumUser getAuthor() { return author; }
    public TopicType getType() { return type; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getStartsAt() { return startsAt; }
    public String getLocation() { return location; }
    public Integer getCapacity() { return capacity; }
    public MeetingStatus getMeetingStatus() { return meetingStatus; }
    public List<ForumMessage> getMessages() { return List.copyOf(messages); }
    public List<MeetingRegistration> getRegistrations() { return List.copyOf(registrations); }
}

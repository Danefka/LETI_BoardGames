package ru.leti.boardgames.entity.key;

import java.io.Serializable;
import java.util.Objects;

public class MeetingRegistrationId implements Serializable {
    private static final long serialVersionUID = 1L;

    private Long topic;
    private Long user;

    public MeetingRegistrationId() {
    }

    public MeetingRegistrationId(Long topic, Long user) {
        this.topic = Objects.requireNonNull(topic, "topic");
        this.user = Objects.requireNonNull(user, "user");
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof MeetingRegistrationId key)) {
            return false;
        }
        return Objects.equals(topic, key.topic) && Objects.equals(user, key.user);
    }

    @Override
    public int hashCode() {
        return Objects.hash(topic, user);
    }
}

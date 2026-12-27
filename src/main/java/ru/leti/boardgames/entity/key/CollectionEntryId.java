package ru.leti.boardgames.entity.key;

import java.io.Serial;
import java.io.Serializable;
import java.util.Objects;

public class CollectionEntryId implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    private Long user;
    private Long game;

    public CollectionEntryId() {
    }

    public CollectionEntryId(Long user, Long game) {
        this.user = Objects.requireNonNull(user, "user");
        this.game = Objects.requireNonNull(game, "game");
    }

    public Long getUser() {
        return user;
    }

    public Long getGame() {
        return game;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof CollectionEntryId key)) {
            return false;
        }
        return Objects.equals(user, key.user) && Objects.equals(game, key.game);
    }

    @Override
    public int hashCode() {
        return Objects.hash(user, game);
    }
}

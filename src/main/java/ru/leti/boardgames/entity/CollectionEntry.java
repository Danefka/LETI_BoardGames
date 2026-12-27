package ru.leti.boardgames.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.ColumnTransformer;
import ru.leti.boardgames.converter.CollectionStatusConverter;
import ru.leti.boardgames.entity.enums.CollectionStatus;
import ru.leti.boardgames.entity.key.CollectionEntryId;

import java.util.Objects;

@Entity
@Table(name = "collection_entries")
@IdClass(CollectionEntryId.class)
public class CollectionEntry {
    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private ForumUser user;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "game_id", nullable = false, updatable = false)
    private BoardGame game;

    @Convert(converter = CollectionStatusConverter.class)
    @Column(name = "status", nullable = false, columnDefinition = "collection_status")
    @ColumnTransformer(read = "cast(status as varchar)", write = "cast(? as collection_status)")
    private CollectionStatus status;

    protected CollectionEntry() {
    }

    public CollectionEntry(ForumUser user, BoardGame game, CollectionStatus status) {
        this.user = Objects.requireNonNull(user, "user");
        this.game = Objects.requireNonNull(game, "game");
        this.status = Objects.requireNonNull(status, "status");
    }

    public void changeStatus(CollectionStatus status) {
        this.status = Objects.requireNonNull(status, "status");
    }

    public ForumUser getUser() {
        return user;
    }

    public BoardGame getGame() {
        return game;
    }

    public CollectionStatus getStatus() {
        return status;
    }
}

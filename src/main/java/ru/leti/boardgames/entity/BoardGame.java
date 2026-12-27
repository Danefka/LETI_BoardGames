package ru.leti.boardgames.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.hibernate.annotations.ColumnTransformer;
import ru.leti.boardgames.converter.GameGenreConverter;
import ru.leti.boardgames.converter.GameMechanicConverter;
import ru.leti.boardgames.entity.enums.GameGenre;
import ru.leti.boardgames.entity.enums.GameMechanic;
import ru.leti.boardgames.validation.DomainValues;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "board_games")
public class BoardGame {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, columnDefinition = "text")
    private String title;

    @Column(columnDefinition = "text")
    private String description;

    @Column(name = "min_players", nullable = false)
    private int minPlayers;

    @Column(name = "max_players", nullable = false)
    private int maxPlayers;

    @ManyToMany
    @JoinTable(name = "game_publishers",
            joinColumns = @JoinColumn(name = "game_id", nullable = false),
            inverseJoinColumns = @JoinColumn(name = "publisher_id", nullable = false),
            uniqueConstraints = @UniqueConstraint(columnNames = {"game_id", "publisher_id"}))
    private Set<Publisher> publishers = new LinkedHashSet<>();

    @ElementCollection
    @CollectionTable(name = "game_genres",
            joinColumns = @JoinColumn(name = "game_id", nullable = false),
            uniqueConstraints = @UniqueConstraint(columnNames = {"game_id", "genre"}))
    @Column(name = "genre", nullable = false, columnDefinition = "game_genre")
    @Convert(converter = GameGenreConverter.class)
    @ColumnTransformer(forColumn = "genre", write = "cast(? as game_genre)")
    private Set<GameGenre> genres = new LinkedHashSet<>();

    @ElementCollection
    @CollectionTable(name = "game_mechanics",
            joinColumns = @JoinColumn(name = "game_id", nullable = false),
            uniqueConstraints = @UniqueConstraint(columnNames = {"game_id", "mechanic"}))
    @Column(name = "mechanic", nullable = false, columnDefinition = "game_mechanic")
    @Convert(converter = GameMechanicConverter.class)
    @ColumnTransformer(forColumn = "mechanic", write = "cast(? as game_mechanic)")
    private Set<GameMechanic> mechanics = new LinkedHashSet<>();

    protected BoardGame() {
    }

    public BoardGame(String title, String description, int minPlayers, int maxPlayers) {
        this.title = DomainValues.requiredText(title, "title");
        this.description = description;
        setPlayerRange(minPlayers, maxPlayers);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = DomainValues.requiredText(title, "title");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public int getMinPlayers() {
        return minPlayers;
    }

    public int getMaxPlayers() {
        return maxPlayers;
    }

    public void setPlayerRange(int minPlayers, int maxPlayers) {
        if (minPlayers < 1 || maxPlayers < minPlayers) {
            throw new IllegalArgumentException("Число игроков должно удовлетворять условию 1 ≤ минимум ≤ максимум");
        }
        this.minPlayers = minPlayers;
        this.maxPlayers = maxPlayers;
    }

    public Set<Publisher> getPublishers() {
        return Collections.unmodifiableSet(publishers);
    }

    public void addPublisher(Publisher publisher) {
        publishers.add(Objects.requireNonNull(publisher, "publisher"));
    }

    public void removePublisher(Publisher publisher) {
        publishers.remove(publisher);
    }

    public Set<GameGenre> getGenres() {
        return Collections.unmodifiableSet(genres);
    }

    public void addGenre(GameGenre genre) {
        genres.add(Objects.requireNonNull(genre, "genre"));
    }

    public void removeGenre(GameGenre genre) {
        genres.remove(genre);
    }

    public Set<GameMechanic> getMechanics() {
        return Collections.unmodifiableSet(mechanics);
    }

    public void addMechanic(GameMechanic mechanic) {
        mechanics.add(Objects.requireNonNull(mechanic, "mechanic"));
    }

    public void removeMechanic(GameMechanic mechanic) {
        mechanics.remove(mechanic);
    }
}

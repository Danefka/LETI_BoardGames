package ru.leti.boardgames.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.dto.CollectionEntryResponse;
import ru.leti.boardgames.dto.CreateCollectionEntryRequest;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.CollectionEntry;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.entity.enums.CollectionStatus;
import ru.leti.boardgames.entity.key.CollectionEntryId;
import ru.leti.boardgames.mapper.CollectionEntryMapper;
import ru.leti.boardgames.repository.BoardGameRepository;
import ru.leti.boardgames.repository.CollectionEntryRepository;
import ru.leti.boardgames.repository.ForumUserRepository;

import java.util.List;

@Service
@Transactional
public class CollectionEntryService {
    private final CollectionEntryMapper entryMapper;
    private final CollectionEntryRepository entries;
    private final ForumUserRepository users;
    private final BoardGameRepository games;
    private final EntityManager entityManager;

    public CollectionEntryService(CollectionEntryRepository entries, ForumUserRepository users,
                                  BoardGameRepository games, EntityManager entityManager,
                                  CollectionEntryMapper entryMapper) {
        this.entryMapper = entryMapper;
        this.entries = entries;
        this.users = users;
        this.games = games;
        this.entityManager = entityManager;
    }

    @Transactional(readOnly = true)
    public List<CollectionEntryResponse> list(long userId, CollectionStatus status) {
        if (!users.existsById(userId)) {
            throw new EntityNotFoundException("User not found: " + userId);
        }
        List<CollectionEntry> result = status == null
                ? entries.findByUserId(userId)
                : entries.findByUserIdAndStatus(userId, status);
        return result.stream().map(entryMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public CollectionEntryResponse get(long userId, long gameId) {
        return entryMapper.toResponse(findEntry(userId, gameId));
    }

    public CollectionEntryResponse create(long userId, CreateCollectionEntryRequest request) {
        ForumUser user = entityManager.find(ForumUser.class, userId, LockModeType.PESSIMISTIC_WRITE);
        if (user == null) {
            throw new EntityNotFoundException("User not found: " + userId);
        }
        BoardGame game = games.findById(request.gameId())
                .orElseThrow(() -> new EntityNotFoundException("Game not found: " + request.gameId()));
        if (entries.existsById(new CollectionEntryId(userId, request.gameId()))) {
            throw new IllegalStateException("The game is already in this collection");
        }
        CollectionEntry entry = new CollectionEntry(user, game, request.status());
        entityManager.persist(entry);
        entityManager.flush();
        return entryMapper.toResponse(entry);
    }

    public CollectionEntryResponse update(long userId, long gameId, CollectionStatus status) {
        CollectionEntry entry = findEntry(userId, gameId);
        entry.changeStatus(status);
        return entryMapper.toResponse(entry);
    }

    public void delete(long userId, long gameId) {
        entries.delete(findEntry(userId, gameId));
    }

    private CollectionEntry findEntry(long userId, long gameId) {
        return entries.findById(new CollectionEntryId(userId, gameId))
                .orElseThrow(() -> new EntityNotFoundException("Collection entry not found for user "
                        + userId + " and game " + gameId));
    }
}

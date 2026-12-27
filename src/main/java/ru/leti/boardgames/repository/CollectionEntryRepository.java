package ru.leti.boardgames.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.leti.boardgames.entity.CollectionEntry;
import ru.leti.boardgames.entity.enums.CollectionStatus;
import ru.leti.boardgames.entity.key.CollectionEntryId;

import java.util.List;

public interface CollectionEntryRepository extends JpaRepository<CollectionEntry, CollectionEntryId> {
    List<CollectionEntry> findByUserId(Long userId);

    List<CollectionEntry> findByUserIdAndStatus(Long userId, CollectionStatus status);
}

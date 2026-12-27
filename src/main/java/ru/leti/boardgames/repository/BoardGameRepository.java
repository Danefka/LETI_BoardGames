package ru.leti.boardgames.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.leti.boardgames.entity.BoardGame;

import java.util.List;

public interface BoardGameRepository extends JpaRepository<BoardGame, Long> {
    List<BoardGame> findByTitleContainingIgnoreCase(String title);

    List<BoardGame> findByPublishersId(Long publisherId);
}

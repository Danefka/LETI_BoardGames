package ru.leti.boardgames.service;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.dto.BoardGameDto;
import ru.leti.boardgames.dto.PublisherDto;
import ru.leti.boardgames.entity.BoardGame;
import ru.leti.boardgames.entity.Publisher;
import ru.leti.boardgames.mapper.BoardGameMapper;
import ru.leti.boardgames.mapper.PublisherMapper;
import ru.leti.boardgames.repository.BoardGameRepository;
import ru.leti.boardgames.repository.PublisherRepository;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private final BoardGameMapper gameMapper;
    private final PublisherMapper publisherMapper;
    private final BoardGameRepository games;
    private final PublisherRepository publishers;

    public CatalogService(BoardGameRepository games, PublisherRepository publishers,
                          BoardGameMapper gameMapper, PublisherMapper publisherMapper) {
        this.gameMapper = gameMapper;
        this.publisherMapper = publisherMapper;
        this.games = games;
        this.publishers = publishers;
    }

    public List<BoardGameDto.Response> listGames(String title) {
        List<BoardGame> found = title == null || title.isBlank()
                ? games.findAll() : games.findByTitleContainingIgnoreCase(title.strip());
        return found.stream().map(gameMapper::toResponse).toList();
    }

    public BoardGameDto.Response getGame(long id) {
        return gameMapper.toResponse(requireGame(id));
    }

    @Transactional
    public BoardGameDto.Response createGame(BoardGameDto.Request request) {
        BoardGame game = new BoardGame(request.title(), request.description(), request.minPlayers(), request.maxPlayers());
        setGameAssociations(game, request);
        return gameMapper.toResponse(games.save(game));
    }

    @Transactional
    public BoardGameDto.Response updateGame(long id, BoardGameDto.Request request) {
        BoardGame game = requireGame(id);
        setGameAssociations(game, request);
        game.setTitle(request.title());
        game.setDescription(request.description());
        game.setPlayerRange(request.minPlayers(), request.maxPlayers());
        return gameMapper.toResponse(game);
    }

    @Transactional
    public void deleteGame(long id) {
        games.delete(requireGame(id));
        games.flush();
    }

    public List<PublisherDto.Response> listPublishers() {
        return publishers.findAll().stream().map(publisherMapper::toResponse).toList();
    }

    public PublisherDto.Response getPublisher(long id) {
        return publisherMapper.toResponse(requirePublisher(id));
    }

    @Transactional
    public PublisherDto.Response createPublisher(PublisherDto.Request request) {
        return publisherMapper.toResponse(publishers.save(new Publisher(request.name())));
    }

    @Transactional
    public PublisherDto.Response updatePublisher(long id, PublisherDto.Request request) {
        Publisher publisher = requirePublisher(id);
        publisher.setName(request.name());
        publishers.flush();
        return publisherMapper.toResponse(publisher);
    }

    @Transactional
    public void deletePublisher(long id) {
        publishers.delete(requirePublisher(id));
        publishers.flush();
    }

    private BoardGame requireGame(long id) {
        return games.findById(id).orElseThrow(() -> new EntityNotFoundException("Game not found: " + id));
    }

    private Publisher requirePublisher(long id) {
        return publishers.findById(id).orElseThrow(() -> new EntityNotFoundException("Publisher not found: " + id));
    }

    private void setGameAssociations(BoardGame game, BoardGameDto.Request request) {
        List<Publisher> selected = publishers.findAllById(request.publisherIds());
        if (selected.size() != request.publisherIds().size()) {
            Set<Long> missingIds = new LinkedHashSet<>(request.publisherIds());
            selected.forEach(publisher -> missingIds.remove(publisher.getId()));
            throw new EntityNotFoundException("Publishers not found: " + missingIds);
        }

        game.getPublishers().stream().filter(publisher -> !request.publisherIds().contains(publisher.getId()))
                .toList().forEach(game::removePublisher);
        selected.forEach(game::addPublisher);
        game.getGenres().stream().filter(genre -> !request.genres().contains(genre))
                .toList().forEach(game::removeGenre);
        request.genres().forEach(game::addGenre);
        game.getMechanics().stream().filter(mechanic -> !request.mechanics().contains(mechanic))
                .toList().forEach(game::removeMechanic);
        request.mechanics().forEach(game::addMechanic);
    }
}

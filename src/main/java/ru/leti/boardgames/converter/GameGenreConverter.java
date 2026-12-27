package ru.leti.boardgames.converter;

import jakarta.persistence.Converter;
import ru.leti.boardgames.entity.enums.GameGenre;

@Converter
public class GameGenreConverter extends EnumCodeConverter<GameGenre> {
    public GameGenreConverter() {
        super(GameGenre.class);
    }
}

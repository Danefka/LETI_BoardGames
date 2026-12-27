package ru.leti.boardgames.converter;

import jakarta.persistence.Converter;
import ru.leti.boardgames.entity.enums.GameMechanic;

@Converter
public class GameMechanicConverter extends EnumCodeConverter<GameMechanic> {
    public GameMechanicConverter() {
        super(GameMechanic.class);
    }
}

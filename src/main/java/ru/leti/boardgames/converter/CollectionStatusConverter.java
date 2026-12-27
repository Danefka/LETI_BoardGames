package ru.leti.boardgames.converter;

import jakarta.persistence.Converter;
import ru.leti.boardgames.entity.enums.CollectionStatus;

@Converter
public class CollectionStatusConverter extends EnumCodeConverter<CollectionStatus> {
    public CollectionStatusConverter() {
        super(CollectionStatus.class);
    }
}

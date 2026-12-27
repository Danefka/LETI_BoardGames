package ru.leti.boardgames.converter;

import jakarta.persistence.Converter;
import ru.leti.boardgames.entity.enums.TopicType;

@Converter
public class TopicTypeConverter extends EnumCodeConverter<TopicType> {
    public TopicTypeConverter() {
        super(TopicType.class);
    }
}

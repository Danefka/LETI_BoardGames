package ru.leti.boardgames.converter;

import jakarta.persistence.Converter;
import ru.leti.boardgames.entity.enums.MeetingStatus;

@Converter
public class MeetingStatusConverter extends EnumCodeConverter<MeetingStatus> {
    public MeetingStatusConverter() {
        super(MeetingStatus.class);
    }
}

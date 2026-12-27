package ru.leti.boardgames.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.leti.boardgames.entity.MeetingRegistration;
import ru.leti.boardgames.entity.key.MeetingRegistrationId;

import java.util.List;

public interface MeetingRegistrationRepository extends JpaRepository<MeetingRegistration, MeetingRegistrationId> {
    List<MeetingRegistration> findByUserIdOrderByRegisteredAtDesc(long userId);
}

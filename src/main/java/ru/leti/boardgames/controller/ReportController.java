package ru.leti.boardgames.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.leti.boardgames.dto.GameStatistics;
import ru.leti.boardgames.dto.MeetingSummary;
import ru.leti.boardgames.repository.ReportRepository;
import ru.leti.boardgames.security.ForumPrincipal;

import java.util.List;

@Tag(name = "Отчёты")
@RestController
@RequestMapping("/api/reports")
public class ReportController {
    private final ReportRepository reports;

    public ReportController(ReportRepository reports) {
        this.reports = reports;
    }

    @GetMapping("/games")
    @Operation(summary = "Игры по числу владельцев и заинтересованных игроков")
    public List<GameStatistics> games(@RequestParam(defaultValue = "10") @Positive @Max(100) int limit) {
        return reports.games(limit);
    }

    @GetMapping("/meetings")
    @Operation(summary = "Будущие встречи с заданным минимумом свободных мест")
    public List<MeetingSummary> meetings(@RequestParam(defaultValue = "1") @Positive int minSeats) {
        return reports.openMeetings(minSeats);
    }

    @GetMapping("/schedule")
    @Operation(summary = "Мои предстоящие встречи, включая заполненные")
    public List<MeetingSummary> schedule(@AuthenticationPrincipal ForumPrincipal principal) {
        return reports.schedule(principal.getUserId());
    }
}

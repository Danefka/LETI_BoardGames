package ru.leti.boardgames.repository;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.leti.boardgames.dto.GameStatistics;
import ru.leti.boardgames.dto.MeetingSummary;

import java.util.List;

@Repository
@Transactional(readOnly = true)
public class ReportRepository {
    private static final RowMapper<MeetingSummary> MEETING = (rs, row) -> new MeetingSummary(
            rs.getLong("topic_id"), rs.getLong("game_id"), rs.getString("game_title"),
            rs.getTimestamp("starts_at").toInstant(), rs.getString("location"),
            rs.getInt("capacity"), rs.getLong("registered"), rs.getLong("free_seats"));

    private final JdbcClient jdbc;

    public ReportRepository(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public List<GameStatistics> games(int limit) {
        return jdbc.sql("""
                SELECT game_id, title, owners, interested, topic_count
                FROM v_game_statistics
                ORDER BY owners DESC, interested DESC, game_id
                LIMIT :limit
                """).param("limit", limit).query(GameStatistics.class).list();
    }

    public List<MeetingSummary> openMeetings(int minSeats) {
        return jdbc.sql("""
                SELECT * FROM v_meeting_seats WHERE free_seats >= :minSeats
                ORDER BY starts_at, topic_id
                """).param("minSeats", minSeats).query(MEETING).list();
    }

    public List<MeetingSummary> schedule(long userId) {
        return jdbc.sql("SELECT * FROM player_schedule(:userId) ORDER BY starts_at, topic_id")
                .param("userId", userId).query(MEETING).list();
    }
}

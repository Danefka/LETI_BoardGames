package ru.leti.boardgames;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;

import java.sql.SQLException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReportMigrationTest extends BaseTest {

    @Test
    void addingReportsPreservesExistingAdminsAndGames() throws SQLException {
        String schema = "upgrade_" + UUID.randomUUID().toString().replace("-", "");
        jdbc.execute("CREATE SCHEMA " + schema);
        try (var database = new SingleConnectionDataSource(dataSource.getConnection(), true)) {
            database.getConnection().setSchema(schema);
            Flyway.configure().dataSource(database).defaultSchema(schema).target("2").load().migrate();
            var sql = new JdbcTemplate(database);
            sql.update("""
                    INSERT INTO users (username, email, password_hash, created_at, role)
                    VALUES ('existing', 'existing@example.org', 'unused', CURRENT_TIMESTAMP, 'ADMIN')
                    """);
            sql.update("INSERT INTO board_games (title, min_players, max_players) VALUES ('Parks', 1, 5)");
            sql.update("INSERT INTO collection_entries (user_id, game_id, status) VALUES (1, 1, 'owned')");

            var current = Flyway.configure().dataSource(database).defaultSchema(schema).load();
            assertThat(current.migrate().migrationsExecuted).isEqualTo(2);
            assertThat(sql.queryForObject("SELECT count(*) FROM player_schedule(1)", Long.class)).isZero();
            assertThat(sql.queryForObject("SELECT role FROM users WHERE id = 1", String.class)).isEqualTo("ADMIN");
            assertThat(sql.queryForObject("SELECT owners FROM v_game_statistics WHERE title = 'Parks'", Long.class))
                    .isEqualTo(1L);
            assertThat(current.migrate().migrationsExecuted).isZero();
        } finally {
            jdbc.execute("DROP SCHEMA " + schema + " CASCADE");
        }
    }
}

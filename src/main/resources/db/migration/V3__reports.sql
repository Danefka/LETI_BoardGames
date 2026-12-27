CREATE VIEW v_game_statistics AS
SELECT g.id AS game_id, g.title,
       coalesce(c.owners, 0) AS owners,
       coalesce(c.interested, 0) AS interested,
       coalesce(t.topic_count, 0) AS topic_count
FROM board_games g
LEFT JOIN (
    SELECT game_id,
           count(CASE WHEN cast(status AS varchar) = 'owned'
                      THEN 1 END) AS owners,
           count(CASE WHEN cast(status AS varchar) IN
                      ('want_to_buy', 'want_to_play')
                      THEN 1 END) AS interested
    FROM collection_entries GROUP BY game_id
) c ON c.game_id = g.id
LEFT JOIN (
    SELECT game_id, count(*) AS topic_count
    FROM topics GROUP BY game_id
) t ON t.game_id = g.id;

CREATE VIEW v_meeting_seats AS
SELECT t.id AS topic_id, g.id AS game_id, g.title AS game_title,
       t.starts_at, t.location, t.meeting_status, t.capacity,
       coalesce(r.registered, 0) AS registered,
       CASE WHEN t.meeting_status = 'scheduled'
                 AND t.starts_at > CURRENT_TIMESTAMP
            THEN t.capacity - coalesce(r.registered, 0)
            ELSE 0 END AS free_seats
FROM topics t JOIN board_games g ON g.id = t.game_id
LEFT JOIN (
    SELECT topic_id, count(*) AS registered
    FROM meeting_registrations GROUP BY topic_id
) r ON r.topic_id = t.id
WHERE t.type = 'invitation';

CREATE INDEX idx_topics_game_created ON topics(game_id, created_at, id);
CREATE INDEX idx_messages_topic_created ON messages(topic_id, created_at, id);
CREATE INDEX idx_entries_game ON collection_entries(game_id, status);
CREATE INDEX idx_registrations_user ON meeting_registrations(user_id, topic_id);
CREATE INDEX idx_publishers_games ON game_publishers(publisher_id, game_id);

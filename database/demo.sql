BEGIN;
SET LOCAL TIME ZONE 'Europe/Moscow';

SELECT game_id, title, owners, interested, topic_count
FROM v_game_statistics
ORDER BY owners DESC, interested DESC, game_id
LIMIT 5;

SELECT topic_id, game_title, location, registered, free_seats
FROM v_meeting_seats
WHERE free_seats >= 2
ORDER BY starts_at, topic_id
LIMIT 5;

SELECT topic_id, game_title, starts_at, free_seats
FROM player_schedule(3)
ORDER BY starts_at, topic_id;

SELECT g.id, g.title, g.max_players,
       string_agg(p.name, ', ' ORDER BY p.id) AS publishers
FROM board_games g
JOIN game_genres j ON j.game_id = g.id
JOIN game_publishers gp ON gp.game_id = g.id
JOIN publishers p ON p.id = gp.publisher_id
WHERE j.genre = 'strategy' AND 4 BETWEEN g.min_players AND g.max_players
GROUP BY g.id
ORDER BY g.id LIMIT 5;

SELECT t.id, g.title, u.username, m.body
FROM topics t JOIN board_games g ON g.id = t.game_id
JOIN messages m ON m.topic_id = t.id
JOIN users u ON u.id = m.author_id
WHERE t.type = 'question' AND m.is_accepted
ORDER BY t.id LIMIT 5;

INSERT INTO meeting_registrations (topic_id, user_id, registered_at)
VALUES (1, 15, CURRENT_TIMESTAMP);
SELECT topic_id, capacity, registered, free_seats
FROM v_meeting_seats WHERE topic_id = 1;

UPDATE collection_entries SET status = 'owned'
WHERE user_id = 3 AND game_id = 3 AND status = 'want_to_buy'
RETURNING user_id, game_id, status;

ROLLBACK;

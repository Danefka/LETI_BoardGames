BEGIN;
SELECT 'users' AS relation, count(*) AS rows FROM users
UNION ALL SELECT 'publishers', count(*) FROM publishers
UNION ALL SELECT 'board_games', count(*) FROM board_games
UNION ALL SELECT 'game_genres', count(*) FROM game_genres
UNION ALL SELECT 'game_mechanics', count(*) FROM game_mechanics
UNION ALL SELECT 'game_publishers', count(*) FROM game_publishers
UNION ALL SELECT 'collection_entries', count(*) FROM collection_entries
UNION ALL SELECT 'topics', count(*) FROM topics
UNION ALL SELECT 'messages', count(*) FROM messages
UNION ALL SELECT 'meeting_registrations', count(*) FROM meeting_registrations;

DO $$
BEGIN
    IF (SELECT count(*) FROM users) <> 60
       OR (SELECT count(*) FROM users WHERE role = 'ADMIN') <> 1
       OR NOT EXISTS (SELECT 1 FROM users WHERE id = 1 AND role = 'ADMIN')
       OR (SELECT count(*) FROM publishers) <> 8
       OR (SELECT count(*) FROM board_games) <> 60
       OR (SELECT count(*) FROM game_genres) <> 80
       OR (SELECT count(*) FROM game_mechanics) <> 120
       OR (SELECT count(*) FROM game_publishers) <> 75
       OR (SELECT count(*) FROM collection_entries) <> 597
       OR (SELECT count(*) FROM topics) <> 120
       OR (SELECT count(*) FROM messages) <> 120
       OR (SELECT count(*) FROM meeting_registrations) <> 150 THEN
        RAISE EXCEPTION 'Unexpected seed size';
    END IF;
    IF (SELECT count(*) FROM v_game_statistics) <> 60
       OR (SELECT count(*) FROM v_meeting_seats) <> 60
       OR EXISTS (SELECT FROM v_meeting_seats WHERE free_seats < 0
                  OR (meeting_status = 'cancelled' AND free_seats <> 0))
       OR EXISTS (SELECT FROM v_game_statistics g WHERE owners <>
           (SELECT count(*) FROM collection_entries c
            WHERE c.game_id = g.game_id AND c.status = 'owned')) THEN
        RAISE EXCEPTION 'Invalid report totals';
    END IF;
    IF (SELECT count(*) FROM player_schedule(3)) <> 3
       OR (SELECT free_seats FROM v_meeting_seats WHERE topic_id = 1) <> 1 THEN
        RAISE EXCEPTION 'Unexpected schedule. Use a fresh seed for timed tests';
    END IF;
    RAISE NOTICE 'OK: 10 tables, 2 views and player_schedule';
    BEGIN
        INSERT INTO meeting_registrations VALUES (61, 15, now());
        RAISE EXCEPTION 'Question accepted a registration';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'OK: question rejected';
    END;
    BEGIN
        INSERT INTO meeting_registrations VALUES (10, 15, now());
        RAISE EXCEPTION 'Cancelled meeting accepted a registration';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'OK: cancelled meeting rejected';
    END;
    BEGIN
        INSERT INTO meeting_registrations VALUES (2, 2, now());
        RAISE EXCEPTION 'Duplicate registration accepted';
    EXCEPTION WHEN unique_violation THEN
        RAISE NOTICE 'OK: duplicate rejected';
    END;
    INSERT INTO meeting_registrations VALUES (1, 15, now());
    IF (SELECT free_seats FROM v_meeting_seats WHERE topic_id = 1) <> 0 THEN
        RAISE EXCEPTION 'Last seat was not reserved';
    END IF;
    BEGIN
        INSERT INTO meeting_registrations VALUES (1, 16, now());
        RAISE EXCEPTION 'Overbooking allowed';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'OK: overbooking rejected';
    END;
    BEGIN
        UPDATE topics SET capacity = 2 WHERE id = 1;
        RAISE EXCEPTION 'Capacity reduced below the guest count';
    EXCEPTION WHEN check_violation THEN
        RAISE NOTICE 'OK: invalid capacity rejected';
    END;
    BEGIN
        UPDATE collection_entries SET game_id = 9999 WHERE user_id = 3 AND game_id = 3;
        RAISE EXCEPTION 'Unknown game accepted';
    EXCEPTION WHEN foreign_key_violation THEN
        RAISE NOTICE 'OK: unknown game rejected';
    END;
END $$;
ROLLBACK;

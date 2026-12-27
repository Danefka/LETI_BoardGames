INSERT INTO users (id, username, email, password_hash, created_at, role)
SELECT id, username, username || '@example.org',
       '$2a$10$L00rdFbGUq4frDvizKxnoukO/ijVLRq9CICE3gyFqYjN2teWmY/6m',
       CURRENT_TIMESTAMP, user_role
FROM (VALUES (1, 'player01', 'ADMIN'), (2, 'player02', 'USER'), (3, 'player03', 'USER'))
     AS players(id, username, user_role);

INSERT INTO board_games (id, title, min_players, max_players) VALUES
    (1, 'Тайны острова', 2, 4), (2, 'Огни города', 2, 2), (3, 'Легенды севера', 2, 5);
INSERT INTO collection_entries VALUES (1, 1, 'owned'), (2, 1, 'owned');

INSERT INTO topics (id, game_id, author_id, type, title, body, created_at, starts_at, location, capacity, meeting_status)
VALUES
    (1, 1, 1, 'invitation', 'Первая экспедиция', 'Объясню правила.', CURRENT_TIMESTAMP,
     CURRENT_TIMESTAMP + INTERVAL '1 day', 'Клуб, зал 1', 4, 'scheduled'),
    (2, 2, 2, 'invitation', 'Партия на двоих', 'У окна.', CURRENT_TIMESTAMP,
     CURRENT_TIMESTAMP + INTERVAL '2 days', 'Клуб, зал 2', 2, 'scheduled');
INSERT INTO meeting_registrations VALUES
    (1, 1, CURRENT_TIMESTAMP), (1, 3, CURRENT_TIMESTAMP),
    (2, 2, CURRENT_TIMESTAMP), (2, 3, CURRENT_TIMESTAMP);

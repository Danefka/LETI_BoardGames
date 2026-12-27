\set ON_ERROR_STOP on
BEGIN;
SET LOCAL TIME ZONE 'Europe/Moscow';
DO $$
BEGIN
    IF EXISTS (SELECT FROM users) OR EXISTS (SELECT FROM board_games)
        OR EXISTS (SELECT FROM publishers) THEN
        RAISE EXCEPTION 'Seed requires an empty database';
    END IF;
END $$;

INSERT INTO users (id, username, email, password_hash, created_at, role)
SELECT n, 'player' || lpad(n::text, 2, '0'),
       'player' || lpad(n::text, 2, '0') || '@example.org',
       '$2a$10$L00rdFbGUq4frDvizKxnoukO/ijVLRq9CICE3gyFqYjN2teWmY/6m',
       current_date - 90 + n, CASE WHEN n = 1 THEN 'ADMIN' ELSE 'USER' END
FROM generate_series(1, 60) n;

INSERT INTO publishers (id, name) VALUES
    (1, 'Белый кубик'), (2, 'Игровой причал'), (3, 'Пятый ход'),
    (4, 'Шестигранник'), (5, 'Картограф'), (6, 'Тихая гавань'),
    (7, 'Северный ветер'), (8, 'Своя партия');

INSERT INTO board_games (id, title, description, min_players, max_players)
SELECT n, (ARRAY['Тайны','Легенды','Огни','Хроники','Стражи','Карты'])
           [1 + (n-1)/10] || ' ' ||
       (ARRAY['острова','пустыни','лабиринта','города','долины',
              'океана','башни','империи','севера','залива'])
           [1 + (n-1)%10],
       'Продолжительность партии — ' || (20 + 10*(n%7)) || ' мин.',
       2, 3 + n%3
FROM generate_series(1, 60) n;

INSERT INTO game_publishers
SELECT id, 1 + (id-1)%8 FROM board_games
UNION ALL SELECT id, 1 + id%8 FROM board_games WHERE id%4 = 0;

INSERT INTO game_genres
SELECT id, (enum_range(NULL::game_genre))[1 + (id-1)%5]
FROM board_games
UNION ALL
SELECT id, (enum_range(NULL::game_genre))[1 + id%5]
FROM board_games WHERE id%3 = 0;

INSERT INTO game_mechanics
SELECT id, (enum_range(NULL::game_mechanic))[1 + (id+k)%7]
FROM board_games CROSS JOIN generate_series(0, 1) k;

INSERT INTO collection_entries (user_id, game_id, status)
SELECT 1 + (g.id + 7*k - 1)%60, g.id,
       (enum_range(NULL::collection_status))[1 + (g.id + k)%7]
FROM board_games g CROSS JOIN LATERAL generate_series(0, 5 + g.id%9) k;

INSERT INTO topics (id, game_id, author_id, type, title, body, created_at,
                    starts_at, location, capacity, meeting_status)
SELECT id, id, id, 'invitation', 'Играем в «' || title || '»',
       'Собираемся за десять минут до начала.', current_date - 2,
       current_date + (7 + (id-1)%14)::int + time '18:00',
       'Клуб, зал ' || (1 + (id-1)%5), max_players, 'scheduled'
FROM board_games;

INSERT INTO topics (id, game_id, author_id, type, title, body, created_at)
SELECT 60 + id, id, 1 + id%60,
       CASE WHEN id%2 = 1 THEN 'question' ELSE 'discussion' END,
       CASE WHEN id%2 = 1 THEN 'Правила' ELSE 'Впечатления' END
           || ' — ' || title,
       CASE WHEN id%2 = 1 THEN 'Как определить первого игрока?'
            ELSE 'Поделитесь опытом первой партии.' END,
       current_date - 5
FROM board_games;

INSERT INTO messages (id, topic_id, author_id, body, created_at, is_accepted)
SELECT (id-61)*2 + k, id, 1 + (author_id + k - 1)%60,
       CASE WHEN type = 'question' AND k = 1 THEN
               (ARRAY['По жребию.', 'Бросаем кубик.', 'Ходит младший.',
                      'Тянем карту.', 'Выбираем случайно.'])[1 + (id-61)%5]
            WHEN type = 'question' THEN 'Мы бросаем кубик.'
            WHEN k = 1 THEN 'Удобнее играть втроём.'
            ELSE 'Вторую партию сыграли быстрее.' END,
       created_at + k * interval '1 hour', type = 'question' AND k = 1
FROM topics CROSS JOIN generate_series(1, 2) k WHERE id > 60;

INSERT INTO meeting_registrations (topic_id, user_id, registered_at)
SELECT id, 1 + (author_id + k - 1)%60, created_at + k * interval '1 hour'
FROM topics CROSS JOIN LATERAL generate_series(0, 1 + id%2) k
WHERE type = 'invitation';

UPDATE topics SET meeting_status = 'cancelled'
WHERE type = 'invitation' AND id%10 = 0;

ALTER TABLE users ALTER COLUMN id RESTART WITH 61;
ALTER TABLE publishers ALTER COLUMN id RESTART WITH 9;
ALTER TABLE board_games ALTER COLUMN id RESTART WITH 61;
ALTER TABLE topics ALTER COLUMN id RESTART WITH 121;
ALTER TABLE messages ALTER COLUMN id RESTART WITH 121;
COMMIT;

SET TIME ZONE 'UTC';
DO $$
DECLARE
    tab text;
    digest text;
    total bigint;
    called boolean;
BEGIN
    FOREACH tab IN ARRAY ARRAY['users','publishers','board_games',
        'game_genres','game_mechanics','game_publishers','collection_entries',
        'topics','messages','meeting_registrations']
    LOOP
        EXECUTE format(
            'SELECT count(*), md5(string_agg(s, chr(10) ORDER BY s COLLATE "C"))
             FROM (SELECT to_jsonb(t)::text AS s FROM %I t) x', tab)
            INTO total, digest;
        RAISE NOTICE '% % %', tab, total, digest;
    END LOOP;
    FOREACH tab IN ARRAY ARRAY['users','publishers','board_games',
                                'topics','messages']
    LOOP
        EXECUTE format('SELECT last_value, is_called FROM %I', tab || '_id_seq')
            INTO total, called;
        RAISE NOTICE '%_id_seq % %', tab, total, called;
    END LOOP;
END $$;

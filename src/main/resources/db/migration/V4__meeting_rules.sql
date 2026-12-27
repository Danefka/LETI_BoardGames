CREATE FUNCTION player_schedule(p_user_id bigint)
RETURNS SETOF v_meeting_seats
LANGUAGE sql STABLE STRICT AS $$
    SELECT s.*
    FROM meeting_registrations r
    JOIN v_meeting_seats s ON s.topic_id = r.topic_id
    WHERE r.user_id = p_user_id AND s.meeting_status = 'scheduled'
      AND s.starts_at > CURRENT_TIMESTAMP
    ORDER BY s.starts_at, s.topic_id
$$;

CREATE FUNCTION guard_registration() RETURNS trigger
LANGUAGE plpgsql AS $$
DECLARE
    meeting topics%ROWTYPE;
BEGIN
    IF TG_OP = 'UPDATE' AND (OLD.topic_id, OLD.user_id)
        IS DISTINCT FROM (NEW.topic_id, NEW.user_id) THEN
        RAISE EXCEPTION 'Registration keys cannot be changed'
            USING ERRCODE = '23514';
    END IF;

    SELECT * INTO meeting FROM topics
    WHERE id = NEW.topic_id FOR UPDATE;
    IF NOT FOUND THEN
        RAISE EXCEPTION 'Unknown topic %', NEW.topic_id
            USING ERRCODE = '23503';
    END IF;
    IF meeting.type <> 'invitation'
       OR meeting.meeting_status <> 'scheduled'
       OR meeting.starts_at <= clock_timestamp()
       OR NEW.registered_at < meeting.created_at
       OR NEW.registered_at >= meeting.starts_at THEN
        RAISE EXCEPTION 'Registration is closed or timestamp is invalid'
            USING ERRCODE = '23514';
    END IF;
    IF TG_OP = 'INSERT' AND
       (SELECT count(*) FROM meeting_registrations
        WHERE topic_id = NEW.topic_id) >= meeting.capacity THEN
        RAISE EXCEPTION 'Meeting % is full', NEW.topic_id
            USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER check_registration
BEFORE INSERT OR UPDATE ON meeting_registrations
FOR EACH ROW EXECUTE FUNCTION guard_registration();

CREATE FUNCTION guard_meeting() RETURNS trigger
LANGUAGE plpgsql AS $$
BEGIN
    IF NEW.type <> OLD.type THEN
        RAISE EXCEPTION 'Topic type cannot be changed'
            USING ERRCODE = '23514';
    END IF;
    IF NEW.type = 'invitation' AND
        (SELECT count(*) FROM meeting_registrations
         WHERE topic_id = OLD.id) > NEW.capacity THEN
        RAISE EXCEPTION 'Capacity is below the guest count'
            USING ERRCODE = '23514';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER check_meeting
BEFORE UPDATE OF type, capacity ON topics
FOR EACH ROW EXECUTE FUNCTION guard_meeting();

\set ON_ERROR_STOP on
BEGIN;
\ir ../src/main/resources/db/migration/V1__forum_domain.sql
\ir ../src/main/resources/db/migration/V2__user_roles.sql
\ir ../src/main/resources/db/migration/V3__reports.sql
\ir ../src/main/resources/db/migration/V4__meeting_rules.sql
COMMIT;

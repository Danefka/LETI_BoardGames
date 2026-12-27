#!/bin/sh
set -eu
cd "$(dirname "$0")"

export BOARDGAMES_ADMIN_USERNAME='' BOARDGAMES_ADMIN_EMAIL='' BOARDGAMES_ADMIN_PASSWORD=''
export APP_PORT=${APP_PORT:-8080}
compose() { docker compose -p boardgames_demo "$@"; }
demo_sql() { compose exec -T db psql -X -v ON_ERROR_STOP=1 -U boardgames -d boardgames "$@"; }

compose up -d --build --wait
empty=$(demo_sql -Atc 'SELECT NOT (EXISTS (SELECT FROM users) OR EXISTS (SELECT FROM board_games) OR EXISTS (SELECT FROM publishers))')
if [ "$empty" = t ]; then
    demo_sql < database/seed.sql
    demo_sql < database/verify.sql
else
    echo 'В базе уже есть данные. Повторная загрузка пропущена.'
fi

echo "Swagger UI: http://127.0.0.1:$APP_PORT/swagger-ui/index.html"
echo 'Остановка с сохранением данных: docker compose -p boardgames_demo down'

# LETI BoardGames

REST API клуба настольных игр на Java 17, Spring Boot и PostgreSQL 16. Участники ведут коллекции, обсуждают правила и записываются на встречи. Администраторы управляют каталогом и правами доступа.

## Запуск учебного проекта

Запустите Docker Desktop с Compose v2. На macOS откройте `run-demo.command` двойным щелчком. Скрипт собирает приложение, запускает PostgreSQL и загружает учебные данные только в пустую базу. При повторном запуске данные сохраняются. Если порт занят, выполните `APP_PORT=8081 ./run-demo.command`.

Из терминала можно выполнить те же операции вручную. Запустите сервисы из корня проекта без переменных `BOARDGAMES_ADMIN_*`. Две последние команды предназначены для первого запуска с пустой базой.

```sh
docker compose -p boardgames_demo up -d --build --wait
docker compose -p boardgames_demo exec -T db psql -X -U boardgames -d boardgames -v ON_ERROR_STOP=1 < database/seed.sql
docker compose -p boardgames_demo exec -T db psql -X -U boardgames -d boardgames -v ON_ERROR_STOP=1 < database/verify.sql
```

Откройте [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html). В разделе **Вход** выполните `POST /api/auth/login` с учебной учётной записью.

```json
{"email":"player03@example.org","password":"BoardDemo2026!"}
```

Скопируйте `accessToken` и вставьте его в **Authorize** без префикса `Bearer`. Для смены пользователя сначала нажмите **Logout**. Срок действия токена — один час.

| Учебная учётная запись | Роль | Пароль |
|---|---|---|
| player01@example.org | ADMIN | BoardDemo2026! |
| player03@example.org | USER | BoardDemo2026! |

В учебной базе 60 игроков, 60 игр, 8 издателей, 120 тем, 120 сообщений и 150 регистраций. После загрузки `GET /api/reports/schedule` для player03 возвращает встречи № 1, 2 и 3. На третьей встрече нет свободных мест. В запросе `GET /api/reports/meetings` она не появится. Даты встреч отсчитываются от дня загрузки данных.

Семь запросов из ИДЗ можно выполнить в том же контейнере. Скрипт откатывает свои изменения.

```sh
docker compose -p boardgames_demo exec -T db psql -X -U boardgames -d boardgames -v ON_ERROR_STOP=1 < database/demo.sql
```

Для остановки с сохранением данных выполните `docker compose -p boardgames_demo down`. Для повторного запуска используйте `docker compose -p boardgames_demo up -d --wait`.

В Postman импортируйте [коллекцию](postman/BoardGames.postman_collection.json) и выполните запросы по порядку в Collection Runner. Для своей базы задайте `baseUrl`, `adminEmail` и `adminPassword` в окружении Postman.

### Как показать запись на последнее место

Сценарий рассчитан на свежие данные из `database/seed.sql`. В Swagger UI войдите как `player15@example.org` с учебным паролем из таблицы. Для выполнения операции раскройте её и нажмите **Try it out**, затем **Execute**.

| Действие | Запрос | Что проверить |
|---|---|---|
| Найти стол | `GET /api/topics/open-invitations?gameId=1` | Встреча № 1 «Тайны острова», свободно одно место |
| Занять место | `PUT /api/topics/1/registrations/15` | HTTP 201. При повторе HTTP 200 и прежнее время записи |
| Сравнить два списка | `GET /api/topics/open-invitations?gameId=1` и `GET /api/reports/schedule` | Поиск вернёт пустой массив. Встреча останется в личном расписании с `freeSeats: 0` |
| Освободить место | `DELETE /api/topics/1/registrations/15` | HTTP 204. Приглашение снова доступно в поиске |

Даты учебных встреч привязаны к моменту загрузки. Если они уже прошли, создайте новое приглашение с будущей датой и подставьте его идентификатор и идентификатор игры. Организатор занимает первое место, поэтому для проверки войдите под другим пользователем.

## Запуск со своей PostgreSQL

По умолчанию приложение подключается к `jdbc:postgresql://localhost:5432/boardgames` от имени `postgres`. Активировать профиль Spring не нужно. Создайте пустую базу один раз и укажите параметры подключения в терминале или в конфигурации запуска IntelliJ IDEA. Flyway создаёт и обновляет таблицы при старте приложения.

```sh
createdb -U postgres boardgames
./mvnw -DexcludedGroups=postgres clean package
java -jar target/boardgames.jar
```

Для сборки и запуска из исходников нужна JDK 17. На macOS с несколькими JDK можно выбрать её командой `export JAVA_HOME=$(/usr/libexec/java_home -v 17)`. В Windows используйте `mvnw.cmd`. В IntelliJ IDEA откройте `pom.xml` и запустите `ru.leti.boardgames.BoardGamesApplication`.

Приложение создаёт первого администратора, когда указаны все три параметра `BOARDGAMES_ADMIN_*` и администратора ещё нет. Для отдельной установки в Docker Compose используйте другое имя проекта и собственный пароль БД. Учебные аккаунты предназначены только для локальной демонстрации.

| Переменная | Назначение |
|---|---|
| `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` | Подключение к PostgreSQL при запуске JAR или из IDE |
| `BOARDGAMES_ADMIN_USERNAME`, `BOARDGAMES_ADMIN_EMAIL`, `BOARDGAMES_ADMIN_PASSWORD` | Имя, почта и пароль первого администратора |
| `BOARDGAMES_JWT_SECRET` | Ключ в Base64 длиной от 32 случайных байт. Команда для генерации — `openssl rand -base64 32`. Без переменной при каждом старте создаётся новый ключ |
| `POSTGRES_PASSWORD`, `APP_PORT`, `BOARDGAMES_DB_PORT` | Пароль базы, порт приложения (8080) и порт PostgreSQL на хосте (5433) в Docker Compose |

## Тесты

Для полной проверки создайте отдельную базу `boardgames_test`. По умолчанию тесты подключаются к `localhost:5432` от имени `postgres`. Если нужны другие реквизиты, задайте `BOARDGAMES_TEST_URL` (полный JDBC URL), `BOARDGAMES_TEST_USERNAME` и `BOARDGAMES_TEST_PASSWORD`. Пользователю нужны права на создание схем. Тесты используют схему `boardgames_tests`, а проверка обновления создаёт собственную временную схему.

```sh
createdb -U postgres boardgames_test
./mvnw clean verify
```

Для запуска только модульных тестов без сервера БД выполните `./mvnw -DexcludedGroups=postgres test`. При сборке Docker-образа выполняются эти же модульные тесты.

Для проверки работающего API через Newman выполните команду ниже на учебной базе. Коллекция из 48 запросов создаёт временных пользователей, издателя и игру, проверяет права доступа, запись и отчёты, затем удаляет свои записи. При изменении порта добавьте `--env-var baseUrl=http://127.0.0.1:8081`.

```sh
newman run postman/BoardGames.postman_collection.json
```

## API и права доступа

Все пути в таблице начинаются с `/api`. Без входа доступны регистрация, получение токена и документация. Новые пользователи получают роль USER. Отсутствие авторизации даёт HTTP 401, недостаточные права — 403, ошибка ввода — 400, отсутствие записи — 404, конфликт данных — 409.

| Путь | Действие и ограничения |
|---|---|
| `POST /users`, `POST /auth/login` | Регистрация и вход по email и паролю |
| `/users`, `/users/{id}` | Просмотр пользователей. Изменить или удалить профиль может его владелец |
| `PUT /users/{id}/admin` | Назначить администратора может только ADMIN |
| `/games`, `/publishers` | Чтение и изменение каталога доступны только ADMIN. Параметр `title` фильтрует игры |
| `/users/{userId}/collection` | Просмотр и фильтр по `status`. Записи меняет владелец |
| `/topics`, `/topics/{topicId}/messages` | Темы и сообщения. Редактирование и удаление доступны автору |
| `PUT /topics/{topicId}/accepted-answer/{messageId}?actorId=…` | Автор вопроса выбирает один принятый ответ |
| `GET /topics/open-invitations?gameId=1` | Будущие встречи со свободными местами по конкретной игре |
| `/topics/{topicId}/registrations` | Список участников, запись и выход. Организатор занимает первое место |
| `POST /topics/{topicId}/cancel?actorId=…` | Организатор отменяет встречу с сохранением списка участников |
| `GET /reports/games?limit=5` | Статистика по владельцам, интересу и числу тем. Лимит от 1 до 100, по умолчанию 10 |
| `GET /reports/meetings?minSeats=2` | Будущие встречи с указанным минимумом свободных мест, по умолчанию одно |
| `GET /reports/schedule` | Предстоящие встречи владельца JWT, включая заполненные |

При ошибке проверки параметров поле `errors` указывает, что исправить. Например, для `GET /api/reports/games?limit=101` сервер возвращает HTTP 400 и пояснение в `errors.limit`. Перечисления в JSON передаются по имени, например `"genres": ["FAMILY"]`. Числовые индексы отклоняются.

Список участников упорядочен по времени записи, при совпадении времени — по идентификатору игрока. При чтении каталога и форума Hibernate загружает связанные коллекции группами до 64 объектов. Проверка `BatchLoadingTest` ограничивает число запросов к БД при загрузке 12 игр вместе с издателями, жанрами и механиками.

## Схема и обновление

Запись данных проходит через сервисы и Spring Data JPA. MapStruct преобразует сущности в DTO. Отчёты читают данные представлений через JdbcClient. Миграции Flyway находятся в [src/main/resources/db/migration](src/main/resources/db/migration).

| Версия | Изменения |
|---|---|
| V1 | 10 предметных таблиц и 3 типа ENUM |
| V2 | Роли USER и ADMIN в таблице пользователей |
| V3 | Представления `v_game_statistics` и `v_meeting_seats`, пять индексов |
| V4 | Функция `player_schedule` и триггеры проверки записи и вместимости |

Существующая база с `V2__user_roles.sql` обновляется через Flyway при старте. Перед обновлением сохраните копию. Для старой версии с `V2__reports.sql` нужна отдельная база или перенос данных с учётом различий в схеме. Не переписывайте историю Flyway. Скрипт `database/init.sql` предназначен только для отдельной демонстрации SQL без приложения.

### SQL без Java и проверка восстановления

Нужны утилиты PostgreSQL 16 в PATH и права на создание БД. Для подключения используйте `PGHOST`, `PGPORT`, `PGUSER` и при необходимости `.pgpass`. Укажите свободные имена баз.

```sh
createdb -T template0 boardgames_sql
psql -X -v ON_ERROR_STOP=1 -d boardgames_sql -f database/init.sql
psql -X -v ON_ERROR_STOP=1 -d boardgames_sql -f database/seed.sql
psql -X -v ON_ERROR_STOP=1 -d boardgames_sql -f database/verify.sql
psql -X -v ON_ERROR_STOP=1 -d boardgames_sql -f database/demo.sql
database/check_restore.sh boardgames_sql boardgames_restored
psql -X -v ON_ERROR_STOP=1 -d boardgames_restored -f database/verify.sql
```

`database/backup.sh boardgames_sql` сохраняет архив в `backups/`. Команда `database/restore.sh путь_к_архиву новое_имя` создаёт новую базу и восстанавливает данные одной транзакцией. Для проверки остановите запись в исходную БД. Скрипт `check_restore.sh` сравнивает содержимое 10 таблиц и состояние 5 последовательностей. Роли кластера и права на объекты настраиваются отдельно.

Для проверки гонки за последнее место на свежем наборе выполните в первом сеансе `BEGIN; INSERT INTO meeting_registrations VALUES (1,15,now());`. Во втором выполните `INSERT INTO meeting_registrations VALUES (1,16,now());`. После `COMMIT;` в первом сеансе второй получит ошибку переполнения. Освободите место командой `DELETE FROM meeting_registrations WHERE topic_id=1 AND user_id=15;`.

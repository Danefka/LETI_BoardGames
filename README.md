# LETI BoardGames

REST API клуба настольных игр на Java 17, Spring Boot и PostgreSQL 16. Игроки ведут личные коллекции, обсуждают правила и записываются на встречи. Администраторы управляют каталогом игр и издателей.

## Запуск

Запустите Docker Desktop с Compose v2. В терминале macOS, Linux или Git Bash выполните следующие команды.

```sh
git clone https://github.com/Danefka/LETI_BoardGames.git
cd LETI_BoardGames
sh run-demo.command
```

Скрипт соберёт приложение, запустит PostgreSQL и заполнит пустую базу учебными данными. При повторном запуске достаточно выполнить `sh run-demo.command` из папки проекта.

Откройте [Swagger UI](http://127.0.0.1:8080/swagger-ui/index.html) и выполните `POST /api/auth/login`. Для входа используйте `player03@example.org` (игрок) или `player01@example.org` (администратор). Учебный пароль для обеих записей — `BoardDemo2026!`. Вставьте полученный `accessToken` в **Authorize** без префикса `Bearer`.

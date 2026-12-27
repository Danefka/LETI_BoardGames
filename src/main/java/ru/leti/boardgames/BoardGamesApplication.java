package ru.leti.boardgames;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "Форум настольных игр", version = "1.0",
        description = """
                1. Зарегистрируйтесь через **POST /api/users** или используйте учебную учётную запись из README.
                2. Выполните **POST /api/auth/login** и скопируйте значение `accessToken`.
                3. Нажмите **Authorize**, вставьте токен без слова Bearer и откройте **Отчёты**.

                Расписание и поиск встреч доступны всем участникам. Каталог игр и издателей требует роли ADMIN.
                """),
        security = @SecurityRequirement(name = "bearerAuth"))
@SecurityScheme(name = "bearerAuth", type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class BoardGamesApplication {
    public static void main(String[] args) {
        SpringApplication.run(BoardGamesApplication.class, args);
    }
}

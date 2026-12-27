package ru.leti.boardgames.config;

import jakarta.validation.Validator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.leti.boardgames.dto.CreateUserRequest;
import ru.leti.boardgames.service.ForumUserService;

@Configuration
public class InitialAdminConfiguration {
    @Bean
    ApplicationRunner createInitialAdmin(ForumUserService users, Validator validator,
                                         @Value("${boardgames.admin.username:}") String username,
                                         @Value("${boardgames.admin.email:}") String email,
                                         @Value("${boardgames.admin.password:}") String password) {
        return args -> {
            if (username.isEmpty() && email.isEmpty() && password.isEmpty()) {
                return;
            }
            var request = new CreateUserRequest(username.strip(), email.strip(), password);
            if (!validator.validate(request).isEmpty()) {
                throw new IllegalStateException("Set a valid BOARDGAMES_ADMIN_USERNAME, BOARDGAMES_ADMIN_EMAIL and BOARDGAMES_ADMIN_PASSWORD");
            }
            users.createInitialAdmin(request);
        };
    }
}

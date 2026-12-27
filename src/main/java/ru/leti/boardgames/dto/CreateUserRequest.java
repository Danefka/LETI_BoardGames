package ru.leti.boardgames.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

@Schema(example = """
        {"username":"player","email":"player@example.org","password":"MyExample123!"}
        """)
public record CreateUserRequest(
        @NotBlank String username,
        @NotBlank @Email String email,
        @NotBlank @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password) {
}

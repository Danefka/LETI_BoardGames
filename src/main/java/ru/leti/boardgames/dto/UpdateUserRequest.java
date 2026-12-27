package ru.leti.boardgames.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UpdateUserRequest(
        @NotBlank String username,
        @NotBlank @Email String email,
        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) String password) {
}

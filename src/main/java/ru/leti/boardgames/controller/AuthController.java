package ru.leti.boardgames.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.leti.boardgames.dto.LoginRequest;
import ru.leti.boardgames.dto.LoginResponse;
import ru.leti.boardgames.security.ForumPrincipal;
import ru.leti.boardgames.security.ForumTokens;

import java.nio.charset.StandardCharsets;

@Tag(name = "Вход")
@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthenticationManager authenticationManager;
    private final ForumTokens tokens;

    public AuthController(AuthenticationManager authenticationManager, ForumTokens tokens) {
        this.authenticationManager = authenticationManager;
        this.tokens = tokens;
    }

    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_JSON_VALUE)
    @SecurityRequirements
    @Operation(summary = "Войти по email и паролю", description = "Передавайте accessToken в заголовке Authorization: Bearer <токен>.")
    @ApiResponse(responseCode = "200", description = "JWT выдан", useReturnTypeSchema = true)
    @ApiResponse(responseCode = "401", description = "Неверный email или пароль", content = @Content)
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest credentials) {
        if (credentials.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        Authentication authenticated;
        try {
            authenticated = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(credentials.email(), credentials.password()));
        } catch (BadCredentialsException ex) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        var user = (ForumPrincipal) authenticated.getPrincipal();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(new LoginResponse(user.getUserId(), user.getUsername(), user.getRole().name(), tokens.issue(user.getUserId())));
    }
}

package ru.leti.boardgames.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.leti.boardgames.dto.CreateUserRequest;
import ru.leti.boardgames.dto.UpdateUserRequest;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.mapper.ForumUserMapper;
import ru.leti.boardgames.repository.ForumUserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForumUserServiceTest {
    @Mock private ForumUserRepository users;
    @Mock private PasswordEncoder passwords;
    @Spy private ForumUserMapper userMapper = Mappers.getMapper(ForumUserMapper.class);
    @InjectMocks private ForumUserService service;

    @Test
    void registrationStoresTheEncodedPassword() {
        var request = new CreateUserRequest("anna", "anna@example.test", "table-six");
        when(passwords.encode(request.password())).thenReturn("encoded-password");
        when(users.saveAndFlush(any(ForumUser.class))).thenAnswer(returnsFirstArg());

        var response = service.create(request);

        var saved = ArgumentCaptor.forClass(ForumUser.class);
        verify(users).saveAndFlush(saved.capture());
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("encoded-password");
        assertThat(response.username()).isEqualTo(request.username());
        assertThat(response.email()).isEqualTo(request.email());
    }

    @Test
    void rejectsAPasswordOverTheUtf8ByteLimitBeforeEncodingOrSaving() {
        var request = new CreateUserRequest("anna", "anna@example.test", "я".repeat(37));

        assertThatThrownBy(() -> service.create(request)).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(passwords, users);
    }

    @Test
    void editingTheProfileWithoutAPasswordPreservesTheHash() {
        ForumUser user = new ForumUser("anna", "anna@example.test", "original-hash");
        when(users.findById(12L)).thenReturn(Optional.of(user));

        var response = service.update(12L, new UpdateUserRequest("anna_new", "new@example.test", null));

        assertThat(response.username()).isEqualTo("anna_new");
        assertThat(response.email()).isEqualTo("new@example.test");
        assertThat(user.getPasswordHash()).isEqualTo("original-hash");
        verifyNoInteractions(passwords);
    }
}

package ru.leti.boardgames.security;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.util.ReflectionTestUtils;
import ru.leti.boardgames.entity.ForumUser;
import ru.leti.boardgames.repository.ForumUserRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ForumUserDetailsServiceTest {
    @Mock private ForumUserRepository users;
    @InjectMocks private ForumUserDetailsService details;

    @Test
    void loadsTheAccountIdStoredCredentialsAndForumRoleByEmail() {
        var user = new ForumUser("mira", "mira@example.test", "stored-password-hash");
        ReflectionTestUtils.setField(user, "id", 42L);
        when(users.findByEmail(user.getEmail())).thenReturn(Optional.of(user));

        assertThat(details.loadUserByUsername(user.getEmail())).isInstanceOfSatisfying(ForumPrincipal.class, principal -> {
            assertThat(principal.getUserId()).isEqualTo(42L);
            assertThat(principal.getUsername()).isEqualTo(user.getEmail());
            assertThat(principal.getPassword()).isEqualTo("stored-password-hash");
            assertThat(principal.getAuthorities()).extracting(GrantedAuthority::getAuthority).containsExactly("ROLE_USER");
        });
    }

    @Test
    void unknownEmailCannotAuthenticate() {
        when(users.findByEmail("unknown@example.test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> details.loadUserByUsername("unknown@example.test"))
                .isInstanceOf(UsernameNotFoundException.class);
    }
}

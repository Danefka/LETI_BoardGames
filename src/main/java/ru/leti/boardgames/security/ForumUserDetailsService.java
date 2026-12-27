package ru.leti.boardgames.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import ru.leti.boardgames.repository.ForumUserRepository;

@Service
public class ForumUserDetailsService implements UserDetailsService {
    private final ForumUserRepository users;

    public ForumUserDetailsService(ForumUserRepository users) {
        this.users = users;
    }

    @Override
    public UserDetails loadUserByUsername(String email) {
        return users.findByEmail(email)
                .map(user -> new ForumPrincipal(user, user.getPasswordHash()))
                .orElseThrow(() -> new UsernameNotFoundException("Unknown email"));
    }
}

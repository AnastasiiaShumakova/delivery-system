package org.example.application;

import java.util.Optional;
import org.example.domain.User;
import org.example.support.UseCaseException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceTest {
    private final AuthPorts.Accounts accounts = mock(AuthPorts.Accounts.class);
    private final AuthPorts.Profiles cache = mock(AuthPorts.Profiles.class);
    private final AuthPorts.Tokens tokens = mock(AuthPorts.Tokens.class);
    private final BCryptPasswordEncoder passwords = new BCryptPasswordEncoder(4);
    private final AuthService auth = new AuthService(accounts, passwords, tokens, cache, mock(AuthPorts.Addresses.class));
    private final User customer = new User();

    @BeforeEach
    void customer() {
        customer.setId(42L);
        customer.setUsername("alice");
        customer.setPassword(passwords.encode("correct-password"));
        customer.setRole("USER");
        when(accounts.byUsername("alice")).thenReturn(Optional.of(customer));
    }

    @Test
    void registrationAlwaysCreatesCustomerWithPasswordHash() {
        var request = new RegisterRequest();
        request.setUsername("new-user");
        request.setPassword("some-password");
        auth.register(request);
        verify(accounts).create(argThat(user -> "USER".equals(user.getRole())
            && passwords.matches(request.getPassword(), user.getPassword())));
    }

    @Test
    void validCredentialsIssueTokenForDatabaseIdentity() {
        when(tokens.issue(42, "alice", "USER")).thenReturn("signed");
        assertEquals("signed", auth.login(login("correct-password")));
    }

    @Test
    void invalidPasswordCannotIssueToken() {
        assertEquals(UseCaseException.Kind.UNAUTHORIZED,
            assertThrows(UseCaseException.class, () -> auth.login(login("wrong"))).kind());
        verifyNoInteractions(tokens);
    }

    @Test
    void cacheHitAvoidsPostgresLookup() {
        var profile = new AuthService.Profile(42, "alice", "USER");
        when(cache.get(42)).thenReturn(Optional.of(profile));
        assertEquals(profile, auth.profile(42));
        verify(accounts, never()).byId(42);
    }

    @Test
    void cacheMissStoresPublicProfile() {
        when(accounts.byId(42)).thenReturn(Optional.of(customer));
        when(cache.get(42)).thenReturn(Optional.empty());
        var profile = auth.profile(42);
        verify(cache).put(profile);
        assertEquals("alice", profile.username());
    }

    private LoginRequest login(String password) {
        var request = new LoginRequest();
        request.setUsername("alice");
        request.setPassword(password);
        return request;
    }
}

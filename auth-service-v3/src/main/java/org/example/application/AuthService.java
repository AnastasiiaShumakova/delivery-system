package org.example.application;

import java.nio.charset.StandardCharsets;
import java.util.List;
import org.example.domain.User;
import org.example.domain.SavedAddress;
import org.example.support.UseCaseException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import static org.example.support.UseCaseException.Kind.*;

@Service
public class AuthService {
    private final AuthPorts.Accounts accounts;
    private final PasswordEncoder passwords;
    private final AuthPorts.Tokens tokens;
    private final AuthPorts.Profiles profiles;
    private final AuthPorts.Addresses addresses;

    public AuthService(AuthPorts.Accounts accounts, PasswordEncoder passwords, AuthPorts.Tokens tokens,
                       AuthPorts.Profiles profiles, AuthPorts.Addresses addresses) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.tokens = tokens;
        this.profiles = profiles;
        this.addresses = addresses;
    }

    public String register(RegisterRequest request) {
        createAccount(request.getUsername(), request.getPassword(), "USER");
        return "Пользователь успешно зарегистрирован!";
    }

    public void bootstrapAdmin(String username, String password) {
        if (accounts.byUsername(username).isEmpty()) {
            createAccount(username, password, "ADMIN");
        } else if (!accounts.byUsername(username).orElseThrow().getRole().equals("ADMIN")) {
            throw new IllegalStateException("Bootstrap admin name belongs to an existing customer");
        }
    }

    private void createAccount(String username, String password, String role) {
        if (username == null || !username.matches("[a-zA-Z0-9._-]{3,48}") || password == null
                || password.length() < 8 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new UseCaseException(INVALID, "Use a 3–48 character username and a password of 8 characters to 72 UTF-8 bytes");
        }
        var user = new User();
        user.setUsername(username);
        user.setPassword(passwords.encode(password));
        user.setRole(role);
        accounts.create(user);
    }

    public String login(LoginRequest request) {
        if (request.getUsername() == null || request.getPassword() == null
                || request.getPassword().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw invalidCredentials();
        }
        User user = accounts.byUsername(request.getUsername()).orElseThrow(AuthService::invalidCredentials);
        if (!passwords.matches(request.getPassword(), user.getPassword())) {
            throw invalidCredentials();
        }
        return tokens.issue(user.getId(), user.getUsername(), user.getRole());
    }

    private static UseCaseException invalidCredentials() {
        return new UseCaseException(UNAUTHORIZED, "Invalid username or password");
    }

    public Profile profile(long userId) {
        return profiles.get(userId).orElseGet(() -> {
            var user = accounts.byId(userId).orElseThrow(() -> new UseCaseException(NOT_FOUND, "User not found"));
            var profile = new Profile(user.getId(), user.getUsername(), user.getRole());
            profiles.put(profile);
            return profile;
        });
    }

    public SavedAddress saveAddress(long userId, String label, String address) {
        if (label == null || label.isBlank() || label.length() > 80
                || address == null || address.isBlank() || address.length() > 500) {
            throw new UseCaseException(INVALID, "A label and a delivery address are required");
        }
        return addresses.add(new SavedAddress(userId, label.strip(), address.strip()));
    }

    public List<SavedAddress> addresses(long userId) {
        return addresses.ownedBy(userId);
    }

    public record Profile(long id, String username, String role) {}
}

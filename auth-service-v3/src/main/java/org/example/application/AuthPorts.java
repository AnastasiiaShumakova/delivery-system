package org.example.application;

import java.util.List;
import java.util.Optional;
import org.example.domain.User;
import org.example.domain.SavedAddress;

public final class AuthPorts {
    private AuthPorts() {}

    public interface Accounts {
        Optional<User> byUsername(String username);
        Optional<User> byId(long id);
        User create(User user);
    }

    public interface Profiles {
        Optional<AuthService.Profile> get(long userId);
        void put(AuthService.Profile profile);
    }

    public interface VerificationKeys {
        java.util.Map<String, Object> publicKeys();
    }

    public interface Tokens {
        String issue(long userId, String username, String role);
    }

    public interface Addresses {
        SavedAddress add(SavedAddress address);
        List<SavedAddress> ownedBy(long userId);
    }
}

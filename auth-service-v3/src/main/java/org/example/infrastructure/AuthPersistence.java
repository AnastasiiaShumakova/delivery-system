package org.example.infrastructure;

import java.util.List;
import java.util.Optional;
import org.example.application.AuthPorts.*;
import org.example.domain.*;
import org.example.support.UseCaseException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Repository;

@Repository
public class AuthPersistence implements Accounts, Addresses {
    private final UserRepository users;
    private final SavedAddressRepository addresses;

    public AuthPersistence(UserRepository users, SavedAddressRepository addresses) {
        this.users = users;
        this.addresses = addresses;
    }

    public Optional<User> byUsername(String username) { return users.findByUsername(username); }
    public Optional<User> byId(long id) { return users.findById(id); }

    public User create(User user) {
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw new UseCaseException(UseCaseException.Kind.CONFLICT, "Username already exists");
        }
    }

    public SavedAddress add(SavedAddress address) { return addresses.save(address); }
    public List<SavedAddress> ownedBy(long userId) { return addresses.findByUserIdOrderById(userId); }
}

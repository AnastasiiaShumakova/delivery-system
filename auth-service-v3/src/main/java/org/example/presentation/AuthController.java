package org.example.presentation;

import java.util.List;
import java.util.Map;
import org.example.application.*;
import org.example.domain.SavedAddress;
import org.example.application.AuthPorts.VerificationKeys;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuthController {
    private final AuthService auth;
    private final VerificationKeys signing;

    public AuthController(AuthService auth, VerificationKeys signing) {
        this.auth = auth;
        this.signing = signing;
    }

    @GetMapping("/api/auth/hello")
    public String hello() { return "Auth Service is working!"; }

    @PostMapping("/api/auth/register")
    public String register(@RequestBody RegisterRequest request) { return auth.register(request); }

    @PostMapping("/api/auth/login")
    public String login(@RequestBody LoginRequest request) { return auth.login(request); }

    @GetMapping("/.well-known/jwks.json")
    public Map<String, Object> keys() { return signing.publicKeys(); }

    @GetMapping("/api/auth/me")
    public AuthService.Profile me(@AuthenticationPrincipal Jwt jwt) {
        return auth.profile(Long.parseLong(jwt.getSubject()));
    }

    @GetMapping("/api/auth/addresses")
    public List<SavedAddress> addresses(@AuthenticationPrincipal Jwt jwt) {
        return auth.addresses(Long.parseLong(jwt.getSubject()));
    }

    @PostMapping("/api/auth/addresses")
    @ResponseStatus(HttpStatus.CREATED)
    public SavedAddress addAddress(@AuthenticationPrincipal Jwt jwt, @RequestBody AddressRequest request) {
        return auth.saveAddress(Long.parseLong(jwt.getSubject()), request.label(), request.address());
    }

    public record AddressRequest(String label, String address) {}
}

package org.example.infrastructure;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.*;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.*;
import java.nio.file.*;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import org.example.application.AuthPorts.Tokens;
import org.example.support.ServiceSecurity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtUtil implements Tokens, org.example.application.AuthPorts.VerificationKeys {
    private final RSAKey key;

    public JwtUtil(@Value("${JWT_KEY_FILE:.keys/signing.jwk}") String file) throws Exception {
        Path path = Path.of(file).toAbsolutePath();
        Files.createDirectories(path.getParent());
        if (!Files.exists(path)) {
            var generated = new RSAKeyGenerator(2048).keyID(UUID.randomUUID().toString()).generate();
            Path temporary = Files.createTempFile(path.getParent(), "signing-", ".tmp");
            try {
                if (Files.getFileStore(temporary).supportsFileAttributeView("posix")) {
                    Files.setPosixFilePermissions(temporary, java.nio.file.attribute.PosixFilePermissions.fromString("rw-------"));
                }
                Files.writeString(temporary, generated.toJSONString());
                Files.move(temporary, path, StandardCopyOption.ATOMIC_MOVE);
            } finally {
                Files.deleteIfExists(temporary);
            }
        }
        key = RSAKey.parse(Files.readString(path));
    }

    @Override
    public String issue(long userId, String username, String role) {
        var now = Instant.now();
        var claims = new JWTClaimsSet.Builder()
            .issuer(ServiceSecurity.ISSUER).audience(ServiceSecurity.AUDIENCE)
            .subject(Long.toString(userId)).claim("username", username).claim("role", role)
            .issueTime(Date.from(now)).expirationTime(Date.from(now.plusSeconds(3600))).build();
        var jwt = new SignedJWT(new JWSHeader.Builder(JWSAlgorithm.RS256).keyID(key.getKeyID()).build(), claims);
        try {
            jwt.sign(new RSASSASigner(key));
            return jwt.serialize();
        } catch (JOSEException e) {
            throw new IllegalStateException("Cannot sign access token", e);
        }
    }

    public Map<String, Object> publicKeys() {
        return new JWKSet(key.toPublicJWK()).toJSONObject();
    }
}

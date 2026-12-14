package io.github.kadaferhidup.minibank.auth;

import java.time.Clock;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

/**
 * Daftar token yang sudah logout. JWT tidak bisa "dihapus", jadi id token (jti) dicatat di sini sampai
 * masa berlakunya habis, dan token itu ditolak walaupun tanda tangannya masih sah.
 *
 * <p>Disimpan di memori: cukup untuk satu instance. Untuk banyak instance, pindahkan ke Redis.
 */
@Component
public class TokenDenylist implements OAuth2TokenValidator<Jwt> {

    private final ConcurrentMap<String, Instant> revoked = new ConcurrentHashMap<>();
    private final Clock clock;

    public TokenDenylist(Clock clock) {
        this.clock = clock;
    }

    public void revoke(String tokenId, Instant expiresAt) {
        if (tokenId == null || expiresAt == null) {
            return;
        }
        Instant now = clock.instant();
        revoked.values().removeIf(exp -> exp.isBefore(now));
        if (expiresAt.isAfter(now)) {
            revoked.put(tokenId, expiresAt);
        }
    }

    boolean isRevoked(String tokenId) {
        Instant exp = revoked.get(tokenId);
        return exp != null && exp.isAfter(clock.instant());
    }

    /** Token tanpa id (terbit sebelum fitur logout ini ada) juga ditolak, supaya semuanya bisa dicabut. */
    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        String id = jwt.getId();
        if (id == null || isRevoked(id)) {
            return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Token sudah tidak berlaku", null));
        }
        return OAuth2TokenValidatorResult.success();
    }
}

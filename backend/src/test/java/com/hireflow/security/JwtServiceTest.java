package com.hireflow.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.hireflow.config.AppProperties;
import com.hireflow.domain.RoleName;
import com.hireflow.domain.User;
import com.hireflow.support.TestEntities;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-which-is-definitely-long-enough-1234567890";

    private JwtService service(String secret) {
        AppProperties props = new AppProperties();
        props.getJwt().setSecret(secret);
        props.getJwt().setExpirationMinutes(60);
        return new JwtService(props, TestEntities.clock());
    }

    @Test
    void rejectsMissingOrShortSecret() {
        assertThatThrownBy(() -> service("")).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> service("too-short")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void tokenRoundTripCarriesSubjectAndTokenVersion() {
        JwtService jwt = service(SECRET);
        User user = TestEntities.user(42L, RoleName.RECRUITER);
        user.setTokenVersion(3);
        String token = jwt.generateToken(user, jwt.expiryFromNow());

        Claims claims = jwt.parse(token);
        assertThat(claims.getSubject()).isEqualTo("42");
        assertThat(claims.get("tv", Integer.class)).isEqualTo(3);
        assertThat(claims.get("role", String.class)).isEqualTo("RECRUITER");
    }

    @Test
    void tamperedTokenIsRejected() {
        JwtService jwt = service(SECRET);
        String token = jwt.generateToken(TestEntities.user(1L, RoleName.ADMIN), jwt.expiryFromNow());
        String tampered = token.substring(0, token.length() - 2) + (token.endsWith("A") ? "B" : "A") + "x";
        assertThatThrownBy(() -> jwt.parse(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String foreign = service("another-secret-another-secret-another-secret-123456")
                .generateToken(TestEntities.user(1L, RoleName.ADMIN), Instant.parse("2030-06-15T11:00:00Z"));
        assertThatThrownBy(() -> service(SECRET).parse(foreign)).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredTokenIsRejected() {
        JwtService jwt = service(SECRET);
        String expired = jwt.generateToken(TestEntities.user(1L, RoleName.ADMIN), TestEntities.NOW.minusSeconds(60));
        assertThatThrownBy(() -> jwt.parse(expired)).isInstanceOf(JwtException.class);
    }
}

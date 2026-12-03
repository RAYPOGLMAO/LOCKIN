package com.lockin.util;

import com.lockin.exception.AuthenticationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtUtilTest {

    @Test
    void accessTokenRoundTrip() {
        String token = JwtUtil.issueAccessToken(42L, "alice");
        assertEquals(42L, JwtUtil.parseUserId(token));
    }

    @Test
    void invalidTokenIsRejected() {
        assertThrows(AuthenticationException.class, () -> JwtUtil.parseUserId("not-a-jwt"));
    }
}

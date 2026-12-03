package com.lockin.dao;

import com.lockin.model.RefreshToken;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.Optional;

public interface RefreshTokenDAO {

    RefreshToken create(long userId, String tokenHash, LocalDateTime expiresAt) throws SQLException;

    Optional<RefreshToken> findValidByHash(String tokenHash) throws SQLException;

    boolean revoke(long tokenId) throws SQLException;

    int revokeAllForUser(long userId) throws SQLException;

    RefreshToken rotate(long oldTokenId, long userId, String newTokenHash, LocalDateTime expiresAt) throws SQLException;
}

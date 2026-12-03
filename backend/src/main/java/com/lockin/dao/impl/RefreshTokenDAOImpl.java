package com.lockin.dao.impl;

import com.lockin.config.DatabaseManager;
import com.lockin.dao.RefreshTokenDAO;
import com.lockin.model.RefreshToken;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

public class RefreshTokenDAOImpl implements RefreshTokenDAO {

    private static final String COLUMNS = "id, user_id, token_hash, expires_at, revoked_at, created_at";

    @Override
    public RefreshToken create(long userId, String tokenHash, LocalDateTime expiresAt) throws SQLException {
        String sql = "INSERT INTO refresh_token (user_id, token_hash, expires_at) VALUES (?, ?, ?) RETURNING " + COLUMNS;
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setString(2, tokenHash);
            statement.setTimestamp(3, Timestamp.valueOf(expiresAt));
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    return map(rs);
                }
            }
        }
        throw new SQLException("Unable to create refresh token");
    }

    @Override
    public Optional<RefreshToken> findValidByHash(String tokenHash) throws SQLException {
        String sql = "SELECT " + COLUMNS + " FROM refresh_token "
                + "WHERE token_hash = ? AND revoked_at IS NULL AND expires_at > CURRENT_TIMESTAMP";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, tokenHash);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        }
    }

    @Override
    public boolean revoke(long tokenId) throws SQLException {
        String sql = "UPDATE refresh_token SET revoked_at = CURRENT_TIMESTAMP WHERE id = ? AND revoked_at IS NULL";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, tokenId);
            return statement.executeUpdate() == 1;
        }
    }

    @Override
    public int revokeAllForUser(long userId) throws SQLException {
        String sql = "UPDATE refresh_token SET revoked_at = CURRENT_TIMESTAMP WHERE user_id = ? AND revoked_at IS NULL";
        try (Connection connection = DatabaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            return statement.executeUpdate();
        }
    }

    @Override
    public RefreshToken rotate(long oldTokenId, long userId, String newTokenHash, LocalDateTime expiresAt) throws SQLException {
        try (Connection connection = DatabaseManager.getConnection()) {
            connection.setAutoCommit(false);
            try {
                String revokeSql = "UPDATE refresh_token SET revoked_at = CURRENT_TIMESTAMP "
                        + "WHERE id = ? AND user_id = ? AND revoked_at IS NULL";
                try (PreparedStatement revoke = connection.prepareStatement(revokeSql)) {
                    revoke.setLong(1, oldTokenId);
                    revoke.setLong(2, userId);
                    if (revoke.executeUpdate() != 1) {
                        throw new SQLException("Refresh token is no longer valid");
                    }
                }

                String insertSql = "INSERT INTO refresh_token (user_id, token_hash, expires_at) "
                        + "VALUES (?, ?, ?) RETURNING " + COLUMNS;
                try (PreparedStatement insert = connection.prepareStatement(insertSql)) {
                    insert.setLong(1, userId);
                    insert.setString(2, newTokenHash);
                    insert.setTimestamp(3, Timestamp.valueOf(expiresAt));
                    try (ResultSet rs = insert.executeQuery()) {
                        if (!rs.next()) {
                            throw new SQLException("Unable to rotate refresh token");
                        }
                        RefreshToken rotated = map(rs);
                        connection.commit();
                        return rotated;
                    }
                }
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            } finally {
                connection.setAutoCommit(true);
            }
        }
    }

    private static RefreshToken map(ResultSet rs) throws SQLException {
        RefreshToken token = new RefreshToken();
        token.setId(rs.getLong("id"));
        token.setUserId(rs.getLong("user_id"));
        token.setTokenHash(rs.getString("token_hash"));
        Timestamp expiresAt = rs.getTimestamp("expires_at");
        token.setExpiresAt(expiresAt == null ? null : expiresAt.toLocalDateTime());
        Timestamp revokedAt = rs.getTimestamp("revoked_at");
        token.setRevokedAt(revokedAt == null ? null : revokedAt.toLocalDateTime());
        Timestamp createdAt = rs.getTimestamp("created_at");
        token.setCreatedAt(createdAt == null ? null : createdAt.toLocalDateTime());
        return token;
    }
}

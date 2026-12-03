package com.lockin.dao;

import com.lockin.model.User;

import java.sql.SQLException;
import java.util.Optional;

public interface UserDAO {

    User create(User user) throws SQLException;

    Optional<User> findById(long id) throws SQLException;

    Optional<User> findByUsername(String username) throws SQLException;

    Optional<User> findByEmail(String email) throws SQLException;

    boolean updateProfile(long userId, String username, String email) throws SQLException;

    boolean updatePassword(long userId, String passwordHash) throws SQLException;
}

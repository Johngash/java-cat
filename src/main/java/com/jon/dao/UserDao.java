package com.jon.dao;

import com.jon.model.User;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Data access operations for {@link User} accounts.
 */
public interface UserDao {

    Optional<User> findByUsername(String username) throws SQLException;

    Optional<User> findById(int userId) throws SQLException;

    List<User> findAll() throws SQLException;

    int insert(User user) throws SQLException;

    boolean updatePassword(int userId, String passwordHash) throws SQLException;
}

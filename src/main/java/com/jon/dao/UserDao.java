package com.jon.dao;

import com.jon.model.User;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Data access operations for {@link User} accounts.
 */
public interface UserDao {

    /**
     * Finds a user by unique username.
     *
     * @param username the username to look up
     * @return an {@link Optional} containing the matching user, or empty if not found
     * @throws SQLException if a database access error occurs
     */
    Optional<User> findByUsername(String username) throws SQLException;

    /**
     * Finds a user by primary key.
     *
     * @param userId the user ID to look up
     * @return an {@link Optional} containing the matching user, or empty if not found
     * @throws SQLException if a database access error occurs
     */
    Optional<User> findById(int userId) throws SQLException;

    /**
     * Retrieves all registered users ordered by username.
     *
     * @return list of all users
     * @throws SQLException if a database access error occurs
     */
    List<User> findAll() throws SQLException;

    /**
     * Inserts a new user account and assigns its generated {@code userId}.
     *
     * @param user the user to persist (must contain a hashed password)
     * @return the generated {@code user_id}
     * @throws SQLException if a database access error occurs
     */
    int insert(User user) throws SQLException;

    /**
     * Updates the stored password hash for a user.
     *
     * @param userId       the target user ID
     * @param passwordHash the new salted password hash
     * @return {@code true} if a row was updated
     * @throws SQLException if a database access error occurs
     */
    boolean updatePassword(int userId, String passwordHash) throws SQLException;
}

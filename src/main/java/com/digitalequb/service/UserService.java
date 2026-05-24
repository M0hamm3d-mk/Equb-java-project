package com.digitalequb.service;

import com.digitalequb.dao.UserDAO;
import com.digitalequb.model.Role;
import com.digitalequb.model.User;
import com.digitalequb.util.PasswordHasher;
import com.digitalequb.util.SessionManager;
import com.digitalequb.util.ValidationUtil;

import java.sql.SQLException;
import java.util.Optional;

public class UserService {

    private static final String PASSWORD_DELIMITER = "$";

    private final UserDAO userDAO = new UserDAO();

    public User register(String username, String email, String plainPassword,
                         String firstName, String lastName) throws AuthException {
        validateRegistrationInput(username, email, plainPassword, firstName, lastName);

        String trimmedUsername = username.trim();
        String normalizedEmail = email.trim().toLowerCase();

        try {
            if (userDAO.existsByUsername(trimmedUsername)) {
                throw new AuthException("Username already exists.");
            }
            if (userDAO.existsByEmail(normalizedEmail)) {
                throw new AuthException("Email already exists.");
            }

            String salt = PasswordHasher.generateSalt();
            String hash = PasswordHasher.hash(plainPassword, salt);
            String storedPassword = salt + PASSWORD_DELIMITER + hash;

            User user = new User();
            user.setUsername(trimmedUsername);
            user.setEmail(normalizedEmail);
            user.setPasswordHash(storedPassword);
            user.setFirstName(firstName.trim());
            user.setLastName(lastName.trim());
            user.setRole(Role.MEMBER);

            long id = userDAO.insert(user);
            user.setId(id);
            return user;
        } catch (SQLException e) {
            throw new AuthException("Registration failed. Please try again.");
        }
    }

    public User login(String username, String plainPassword) throws AuthException {
        if (username == null || username.isBlank()) {
            throw new AuthException("Username is required.");
        }
        if (plainPassword == null || plainPassword.isBlank()) {
            throw new AuthException("Password is required.");
        }

        try {
            Optional<User> optionalUser = userDAO.findByUsername(username.trim());
            if (optionalUser.isEmpty()) {
                throw new AuthException("Invalid username or password.");
            }

            User user = optionalUser.get();
            if (!verifyPassword(plainPassword, user.getPasswordHash())) {
                throw new AuthException("Invalid username or password.");
            }

            SessionManager.getInstance().setCurrentUser(user);
            return user;
        } catch (SQLException e) {
            throw new AuthException("Login failed. Please try again.");
        }
    }

    public void logout() {
        SessionManager.getInstance().clear();
    }

    private boolean verifyPassword(String plainPassword, String storedPassword) {
        String[] parts = storedPassword.split("\\" + PASSWORD_DELIMITER, 2);
        if (parts.length != 2) {
            return false;
        }
        return PasswordHasher.verify(plainPassword, parts[0], parts[1]);
    }

    private void validateRegistrationInput(String username, String email, String password,
                                           String firstName, String lastName) throws AuthException {
        if (username == null || username.isBlank()) {
            throw new AuthException("Username is required.");
        }
        if (!ValidationUtil.isValidUsername(username)) {
            throw new AuthException("Username must be 3–30 characters: letters, numbers, underscore only.");
        }
        if (email == null || email.isBlank()) {
            throw new AuthException("Email is required.");
        }
        if (!ValidationUtil.isValidEmail(email)) {
            throw new AuthException("Invalid email format.");
        }
        if (password == null || password.length() < 6) {
            throw new AuthException("Password must be at least 6 characters.");
        }
        if (firstName == null || firstName.isBlank()) {
            throw new AuthException("First name is required.");
        }
        if (lastName == null || lastName.isBlank()) {
            throw new AuthException("Last name is required.");
        }
    }
}
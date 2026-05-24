package com.digitalequb.service;

import com.digitalequb.dao.UserDAO;
import com.digitalequb.model.User;
import com.digitalequb.util.PasswordHasher;
import com.digitalequb.util.SessionManager;
import com.digitalequb.util.ValidationUtil;

import java.sql.SQLException;

public class ProfileService {

    private static final String PASSWORD_DELIMITER = "$";
    private static final int MIN_PASSWORD_LENGTH = 6;

    private final UserDAO userDAO = new UserDAO();

    public User getCurrentUserProfile() throws ProfileException {
        User sessionUser = requireLoggedInUser();
        try {
            User user = userDAO.findById(sessionUser.getId())
                    .orElseThrow(() -> new ProfileException("User account not found."));
            return SessionManager.sanitizeForSession(user);
        } catch (SQLException e) {
            throw new ProfileException("Failed to load profile.");
        }
    }

    public User updateProfile(String username, String firstName, String lastName, String email)
            throws ProfileException {
        User sessionUser = requireLoggedInUser();
        validateProfileInput(username, firstName, lastName, email);

        String trimmedUsername = username.trim();
        String normalizedEmail = email.trim().toLowerCase();

        try {
            if (userDAO.existsByUsernameForOtherUser(trimmedUsername, sessionUser.getId())) {
                throw new ProfileException("Username is already taken.");
            }
            if (userDAO.existsByEmailForOtherUser(normalizedEmail, sessionUser.getId())) {
                throw new ProfileException("Email is already used by another account.");
            }

            userDAO.updateProfile(
                    sessionUser.getId(),
                    trimmedUsername,
                    firstName.trim(),
                    lastName.trim(),
                    normalizedEmail
            );

            User updated = userDAO.findById(sessionUser.getId())
                    .orElseThrow(() -> new ProfileException("User account not found."));
            User sessionSafe = SessionManager.sanitizeForSession(updated);
            SessionManager.getInstance().updateCurrentUser(sessionSafe);
            return sessionSafe;
        } catch (SQLException e) {
            throw new ProfileException("Failed to update profile.");
        }
    }

    public void changePassword(String currentPassword, String newPassword, String confirmPassword)
            throws ProfileException {
        User sessionUser = requireLoggedInUser();
        validatePasswordChange(currentPassword, newPassword, confirmPassword);

        try {
            User stored = userDAO.findById(sessionUser.getId())
                    .orElseThrow(() -> new ProfileException("User account not found."));

            if (!verifyPassword(currentPassword, stored.getPasswordHash())) {
                throw new ProfileException("Current password is incorrect.");
            }

            if (verifyPassword(newPassword, stored.getPasswordHash())) {
                throw new ProfileException("New password must be different from current password.");
            }

            String salt = PasswordHasher.generateSalt();
            String hash = PasswordHasher.hash(newPassword, salt);
            String storedPassword = salt + PASSWORD_DELIMITER + hash;

            userDAO.updatePassword(sessionUser.getId(), storedPassword);
        } catch (SQLException e) {
            throw new ProfileException("Failed to change password.");
        }
    }

    private void validateProfileInput(String username, String firstName, String lastName, String email)
            throws ProfileException {
        if (username == null || username.isBlank()) {
            throw new ProfileException("Username is required.");
        }
        if (!ValidationUtil.isValidUsername(username)) {
            throw new ProfileException("Username must be 3–30 characters: letters, numbers, underscore only.");
        }
        if (firstName == null || firstName.isBlank()) {
            throw new ProfileException("First name is required.");
        }
        if (lastName == null || lastName.isBlank()) {
            throw new ProfileException("Last name is required.");
        }
        if (email == null || email.isBlank()) {
            throw new ProfileException("Email is required.");
        }
        if (!ValidationUtil.isValidEmail(email)) {
            throw new ProfileException("Invalid email format.");
        }
    }

    private void validatePasswordChange(String currentPassword, String newPassword, String confirmPassword)
            throws ProfileException {
        if (currentPassword == null || currentPassword.isBlank()) {
            throw new ProfileException("Current password is required.");
        }
        if (newPassword == null || newPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new ProfileException("New password must be at least " + MIN_PASSWORD_LENGTH + " characters.");
        }
        if (!newPassword.equals(confirmPassword)) {
            throw new ProfileException("New password and confirmation do not match.");
        }
    }

    private boolean verifyPassword(String plainPassword, String storedPassword) {
        if (storedPassword == null || storedPassword.isBlank()) {
            return false;
        }
        String[] parts = storedPassword.split("\\" + PASSWORD_DELIMITER, 2);
        if (parts.length != 2) {
            return false;
        }
        return PasswordHasher.verify(plainPassword, parts[0], parts[1]);
    }

    private User requireLoggedInUser() throws ProfileException {
        return SessionManager.getInstance().getCurrentUser()
                .orElseThrow(() -> new ProfileException("You must be logged in."));
    }
}

package com.digitalequb.util;

import com.digitalequb.model.User;

import java.util.Optional;
import java.util.OptionalLong;

public final class SessionManager {

    private static final SessionManager INSTANCE = new SessionManager();

    private User currentUser;
    private Runnable onUserProfileUpdated;

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    public void setOnUserProfileUpdated(Runnable listener) {
        this.onUserProfileUpdated = listener;
    }

    public void setCurrentUser(User user) {
        this.currentUser = sanitizeForSession(user);
        notifyProfileUpdated();
    }

    public void updateCurrentUser(User user) {
        if (user == null || currentUser == null || currentUser.getId() != user.getId()) {
            setCurrentUser(user);
            return;
        }
        currentUser.setUsername(user.getUsername());
        currentUser.setEmail(user.getEmail());
        currentUser.setFirstName(user.getFirstName());
        currentUser.setLastName(user.getLastName());
        currentUser.setRole(user.getRole());
        currentUser.setCreatedAt(user.getCreatedAt());
        currentUser.setPasswordHash(null);
        notifyProfileUpdated();
    }

    public Optional<User> getCurrentUser() {
        return Optional.ofNullable(currentUser);
    }

    public static User sanitizeForSession(User user) {
        if (user == null) {
            return null;
        }
        User sessionUser = new User();
        sessionUser.setId(user.getId());
        sessionUser.setUsername(user.getUsername());
        sessionUser.setEmail(user.getEmail());
        sessionUser.setFirstName(user.getFirstName());
        sessionUser.setLastName(user.getLastName());
        sessionUser.setRole(user.getRole());
        sessionUser.setCreatedAt(user.getCreatedAt());
        return sessionUser;
    }

    private void notifyProfileUpdated() {
        if (onUserProfileUpdated != null) {
            onUserProfileUpdated.run();
        }
    }

    public void setCurrentUserId(long userId) {
        if (currentUser != null) {
            currentUser.setId(userId);
        }
    }

    public OptionalLong getCurrentUserId() {
        return currentUser == null
                ? OptionalLong.empty()
                : OptionalLong.of(currentUser.getId());
    }

    public boolean isLoggedIn() {
        return currentUser != null;
    }

    public void clear() {
        this.currentUser = null;
    }
}
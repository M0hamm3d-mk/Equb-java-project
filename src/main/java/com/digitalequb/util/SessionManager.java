package com.digitalequb.util;

import com.digitalequb.model.User;

import java.util.Optional;
import java.util.OptionalLong;

public final class SessionManager {

    private static final SessionManager INSTANCE = new SessionManager();

    private User currentUser;

    private SessionManager() {
    }

    public static SessionManager getInstance() {
        return INSTANCE;
    }

    public void setCurrentUser(User user) {
        this.currentUser = user;
    }

    public Optional<User> getCurrentUser() {
        return Optional.ofNullable(currentUser);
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
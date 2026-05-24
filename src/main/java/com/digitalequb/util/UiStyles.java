package com.digitalequb.util;

import javafx.scene.Scene;

import java.util.Objects;

/**
 * Loads shared stylesheets onto a JavaFX scene.
 */
public final class UiStyles {

    private static final String THEME = "/css/theme.css";
    private static final String WELCOME = "/css/welcome.css";
    private static final String AUTH = "/css/auth.css";
    private static final String DASHBOARD = "/css/dashboard.css";

    private UiStyles() {
    }

    public static void applyTheme(Scene scene) {
        Objects.requireNonNull(scene, "scene");
        addIfAbsent(scene, THEME);
    }

    public static void applyWelcome(Scene scene) {
        applyTheme(scene);
        addIfAbsent(scene, WELCOME);
    }

    public static void applyAuth(Scene scene) {
        applyTheme(scene);
        addIfAbsent(scene, AUTH);
    }

    public static void applyDashboard(Scene scene) {
        applyTheme(scene);
        addIfAbsent(scene, DASHBOARD);
    }

    private static void addIfAbsent(Scene scene, String resourcePath) {
        String url = Objects.requireNonNull(
                UiStyles.class.getResource(resourcePath),
                "Stylesheet not found: " + resourcePath
        ).toExternalForm();
        if (!scene.getStylesheets().contains(url)) {
            scene.getStylesheets().add(url);
        }
    }
}

package com.digitalequb.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class AppConfig {

    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream in = AppConfig.class.getClassLoader()
                .getResourceAsStream("application.properties")) {
            if (in == null) {
                throw new IllegalStateException("application.properties not found");
            }
            PROPERTIES.load(in);
        } catch (IOException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private AppConfig() {}

    public static String get(String key) {
        return PROPERTIES.getProperty(key);
    }

    public static String getDbUrl() {
        return get("db.url");
    }

    public static String getDbUser() {
        return get("db.user");
    }

    public static String getDbPassword() {
        return get("db.password");
    }

    public static long getMaxUploadBytes() {
        String mb = get("upload.max.size.mb");
        int sizeMb = 5;
        if (mb != null && !mb.isBlank()) {
            try {
                sizeMb = Integer.parseInt(mb.trim());
            } catch (NumberFormatException ignored) {
                sizeMb = 5;
            }
        }
        return (long) sizeMb * 1024 * 1024;
    }
}
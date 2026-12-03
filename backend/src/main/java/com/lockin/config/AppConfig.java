package com.lockin.config;

public final class AppConfig {

    private static final String DB_URL = read("LOCKIN_DB_URL", "jdbc:postgresql://localhost:5432/lockin");
    private static final String DB_USER = read("LOCKIN_DB_USER", "lockin");
    private static final String DB_PASSWORD = read("LOCKIN_DB_PASSWORD", "lockin");
    private static final int DB_POOL_SIZE = readInt("LOCKIN_DB_POOL_SIZE", 10);
    private static final String JWT_SECRET = read("LOCKIN_JWT_SECRET", "lockin-development-secret-change-me-in-production");
    private static final int ACCESS_TOKEN_TTL_MINUTES = readInt("LOCKIN_ACCESS_TOKEN_TTL_MINUTES", 60);
    private static final int REFRESH_TOKEN_TTL_DAYS = readInt("LOCKIN_REFRESH_TOKEN_TTL_DAYS", 30);

    private AppConfig() {
    }

    public static String getDbUrl() {
        return DB_URL;
    }

    public static String getDbUser() {
        return DB_USER;
    }

    public static String getDbPassword() {
        return DB_PASSWORD;
    }

    public static int getDbPoolSize() {
        return DB_POOL_SIZE;
    }

    public static String getJwtSecret() {
        return JWT_SECRET;
    }

    public static int getAccessTokenTtlMinutes() {
        return ACCESS_TOKEN_TTL_MINUTES;
    }

    public static int getRefreshTokenTtlDays() {
        return REFRESH_TOKEN_TTL_DAYS;
    }

    private static String read(String key, String fallback) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            value = System.getProperty(key);
        }
        return (value == null || value.isBlank()) ? fallback : value;
    }

    private static int readInt(String key, int fallback) {
        try {
            return Integer.parseInt(read(key, String.valueOf(fallback)));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}

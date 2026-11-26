package com.transit.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads database configuration from environment variables or a local {@code .env} file.
 */
public final class EnvConfig {

    private static final String DEFAULT_DB = "transit_planner";

    private final String mongoUri;
    private final String mongoDatabase;

    private EnvConfig(String mongoUri, String mongoDatabase) {
        this.mongoUri = mongoUri;
        this.mongoDatabase = mongoDatabase;
    }

    public static EnvConfig load(Path envFilePath) {
        Map<String, String> dotenv = readDotEnv(envFilePath);

        String uri = firstNonBlank(
                System.getenv("MONGODB_URI"),
                dotenv.get("MONGODB_URI"));
        String db = firstNonBlank(
                System.getenv("MONGODB_DB"),
                dotenv.get("MONGODB_DB"),
                DEFAULT_DB);

        return new EnvConfig(uri, db);
    }

    public String getMongoUri() {
        return mongoUri;
    }

    public String getMongoDatabase() {
        return mongoDatabase;
    }

    public boolean hasMongoUri() {
        return mongoUri != null && !mongoUri.isBlank();
    }

    public static String extractHost(String uri) {
        if (uri == null || uri.isBlank()) {
            return "";
        }
        int schemeEnd = uri.indexOf("://");
        String rest = schemeEnd >= 0 ? uri.substring(schemeEnd + 3) : uri;
        int at = rest.lastIndexOf('@');
        if (at >= 0) {
            rest = rest.substring(at + 1);
        }
        int slash = rest.indexOf('/');
        if (slash >= 0) {
            rest = rest.substring(0, slash);
        }
        int q = rest.indexOf('?');
        if (q >= 0) {
            rest = rest.substring(0, q);
        }
        return rest;
    }

    public static String maskUri(String uri) {
        if (uri == null || uri.isBlank()) {
            return "";
        }
        int schemeEnd = uri.indexOf("://");
        if (schemeEnd < 0) {
            return uri;
        }
        int at = uri.indexOf('@', schemeEnd + 3);
        if (at < 0) {
            return uri;
        }
        int colon = uri.indexOf(':', schemeEnd + 3);
        if (colon < 0 || colon > at) {
            return uri;
        }
        return uri.substring(0, colon + 1) + "***" + uri.substring(at);
    }

    private static Map<String, String> readDotEnv(Path envFilePath) {
        Map<String, String> map = new LinkedHashMap<>();
        if (envFilePath == null || !Files.isRegularFile(envFilePath)) {
            return map;
        }
        try {
            List<String> lines = Files.readAllLines(envFilePath, StandardCharsets.UTF_8);
            for (String line : lines) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int eq = trimmed.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = trimmed.substring(0, eq).trim();
                String val = trimmed.substring(eq + 1).trim();
                if ((val.startsWith("\"") && val.endsWith("\""))
                        || (val.startsWith("'") && val.endsWith("'"))) {
                    if (val.length() >= 2) {
                        val = val.substring(1, val.length() - 1);
                    }
                }
                map.put(key, val);
            }
        } catch (IOException ignored) {
            // Best-effort .env loading
        }
        return map;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}

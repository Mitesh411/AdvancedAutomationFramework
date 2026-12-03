package org.miteshdandade.resources;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Properties;

/**
 * Centralized configuration loader supporting GlobalData.properties,
 * environment-specific overlays (config-{env}.properties), system properties (-Dkey=val),
 * and environment variable overrides (UPPER_SNAKE_CASE).
 */
public final class ConfigReader {

    private static final Path RESOURCES_DIR = Paths.get(
            System.getProperty("user.dir"), "src", "main", "java", "org", "miteshdandade", "resources"
    );
    private static final Properties PROPERTIES = loadProperties();

    private ConfigReader() {
    }

    private static Properties loadProperties() {
        Properties props = new Properties();
        Path globalPath = RESOURCES_DIR.resolve("GlobalData.properties");
        loadIfExists(props, globalPath);

        String env = firstNonBlank(
                System.getProperty("env"),
                System.getenv("ENV"),
                props.getProperty("env", "qa")
        );
        Path envPath = RESOURCES_DIR.resolve("config-" + env.toLowerCase(Locale.ROOT) + ".properties");
        loadIfExists(props, envPath);
        return props;
    }

    private static void loadIfExists(Properties props, Path path) {
        if (Files.exists(path)) {
            try (InputStream is = Files.newInputStream(path)) {
                props.load(is);
            } catch (IOException e) {
                throw new IllegalStateException("Failed to load configuration file: " + path, e);
            }
        }
    }

    public static String get(String key) {
        String sysProp = System.getProperty(key);
        if (sysProp != null && !sysProp.isBlank()) {
            return sysProp.trim();
        }
        String envKey = toEnvKey(key);
        String envVal = System.getenv(envKey);
        if (envVal != null && !envVal.isBlank()) {
            return envVal.trim();
        }
        String propVal = PROPERTIES.getProperty(key);
        return propVal != null ? propVal.trim() : null;
    }

    public static String getOrDefault(String key, String defaultValue) {
        String value = get(key);
        return (value != null && !value.isBlank()) ? value : defaultValue;
    }

    public static String getRequired(String key) {
        String value = get(key);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing required configuration '" + key + "'. Provide via -D" + key
                            + "=... or environment variable " + toEnvKey(key));
        }
        return value;
    }

    /**
     * Resolves ${KEY} or ${KEY:default} placeholders using ConfigReader lookup.
     */
    public static String resolvePlaceholders(String input) {
        if (input == null || !input.contains("${")) {
            return input;
        }
        StringBuilder result = new StringBuilder();
        int idx = 0;
        while (idx < input.length()) {
            int start = input.indexOf("${", idx);
            if (start < 0) {
                result.append(input.substring(idx));
                break;
            }
            result.append(input, idx, start);
            int end = input.indexOf('}', start + 2);
            if (end < 0) {
                result.append(input.substring(start));
                break;
            }
            String token = input.substring(start + 2, end);
            int colon = token.indexOf(':');
            if (colon >= 0) {
                String key = token.substring(0, colon).trim();
                String def = token.substring(colon + 1);
                result.append(getOrDefault(key, def));
            } else {
                result.append(getRequired(token.trim()));
            }
            idx = end + 1;
        }
        return result.toString();
    }

    public static int getInt(String key, int defaultValue) {
        String value = get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Integer.parseInt(value);
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        String value = get(key);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return Boolean.parseBoolean(value);
    }

    private static String toEnvKey(String key) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (Character.isUpperCase(c) && i > 0) {
                sb.append('_');
            }
            sb.append(Character.toUpperCase(c));
        }
        return sb.toString().replace('.', '_').replace('-', '_');
    }

    private static String firstNonBlank(String... candidates) {
        for (String candidate : candidates) {
            if (candidate != null && !candidate.isBlank()) {
                return candidate.trim();
            }
        }
        return "";
    }
}

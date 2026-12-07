package com.mobile.automation.config;

import com.mobile.automation.exceptions.FrameworkException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Central access point for framework configuration.
 *
 * <p>Values are resolved in this order (first non-blank wins):</p>
 * <ol>
 *     <li>JVM system property, e.g. {@code mvn test -Dplatform=ios}</li>
 *     <li>Environment variable, key upper-cased with dots replaced by underscores
 *         (e.g. {@code appium.server.url} -> {@code APPIUM_SERVER_URL})</li>
 *     <li>{@code config.properties} on the classpath (src/test/resources)</li>
 * </ol>
 *
 * <p>This lets the same suite run locally and on CI without editing files.</p>
 */
public final class ConfigReader {

    /** Name of the properties file loaded from the classpath. */
    private static final String CONFIG_FILE = "config.properties";

    /** Properties loaded once when the class is first used. */
    private static final Properties PROPERTIES = new Properties();

    // Loads config.properties once; fails fast if the file is missing.
    static {
        try (InputStream in = ConfigReader.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (in == null) {
                throw new FrameworkException(CONFIG_FILE + " not found on the classpath");
            }
            PROPERTIES.load(in);
        } catch (IOException e) {
            throw new FrameworkException("Unable to load " + CONFIG_FILE, e);
        }
    }

    /** Utility class: not meant to be instantiated. */
    private ConfigReader() {
    }

    /**
     * Returns the value for a key using the lookup order described on the class.
     *
     * @param key property key, e.g. {@code "appium.server.url"}
     * @return the trimmed value, or {@code null} if the key is not defined anywhere
     */
    public static String get(String key) {
        String value = System.getProperty(key);
        if (isBlank(value)) {
            value = System.getenv(key.toUpperCase().replace('.', '_'));
        }
        if (isBlank(value)) {
            value = PROPERTIES.getProperty(key);
        }
        return value == null ? null : value.trim();
    }

    /**
     * Returns the value for a key, or a default when it is missing or blank.
     *
     * @param key          property key
     * @param defaultValue value returned when the key has no non-blank value
     * @return the configured value or {@code defaultValue}
     */
    public static String get(String key, String defaultValue) {
        String value = get(key);
        return isBlank(value) ? defaultValue : value;
    }

    /**
     * Returns the value for a key as an {@code int}.
     *
     * @param key          property key, e.g. {@code "explicit.wait"}
     * @param defaultValue value returned when the key has no non-blank value
     * @return the parsed integer or {@code defaultValue}
     * @throws NumberFormatException if the configured value is not a valid integer
     */
    public static int getInt(String key, int defaultValue) {
        String value = get(key);
        return isBlank(value) ? defaultValue : Integer.parseInt(value);
    }

    /**
     * Returns the value for a key as a {@code boolean}.
     * Only {@code "true"} (case-insensitive) is treated as true.
     *
     * @param key          property key, e.g. {@code "no.reset"}
     * @param defaultValue value returned when the key has no non-blank value
     * @return the parsed boolean or {@code defaultValue}
     */
    public static boolean getBoolean(String key, boolean defaultValue) {
        String value = get(key);
        return isBlank(value) ? defaultValue : Boolean.parseBoolean(value);
    }

    /**
     * Null-safe blank check used throughout the framework.
     *
     * @param value text to check
     * @return {@code true} if the value is {@code null}, empty or only whitespace
     */
    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}

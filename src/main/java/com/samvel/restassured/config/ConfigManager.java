package com.samvel.restassured.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class ConfigManager {

    private static final Logger log = LoggerFactory.getLogger(ConfigManager.class);
    private static final String CONFIG_FILE = "config.properties";
    private static final Properties properties = new Properties();

    static {
        try (InputStream inputStream = ConfigManager.class.getClassLoader().getResourceAsStream(CONFIG_FILE)) {
            if (inputStream == null) {
                throw new IllegalStateException("Unable to find " + CONFIG_FILE + " on classpath");
            }
            properties.load(inputStream);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load " + CONFIG_FILE, e);
        }
    }

    private ConfigManager() {
    }

    public static String getBaseUrl() {
        return get("baseUrl");
    }

    public static int getConnectionTimeout() {
        return getInt("connectionTimeout");
    }

    public static int getSocketTimeout() {
        return getInt("socketTimeout");
    }

    public static int getRequestTimeout() {
        return getInt("requestTimeout");
    }

    public static String get(String key) {
        String systemProperty = System.getProperty(key);
        if (systemProperty != null && !systemProperty.isBlank()) {
            return systemProperty;
        }

        String envKey = camelToUpperSnakeCase(key);
        String envValue = System.getenv(envKey);
        if (envValue != null && !envValue.isBlank()) {
            return envValue;
        }

        String fileValue = properties.getProperty(key);
        if (fileValue == null) {
            throw new IllegalStateException("Missing required configuration key: " + key);
        }
        return fileValue;
    }

    private static int getInt(String key) {
        String value = get(key);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            log.warn("Configuration key '{}' has non-numeric value '{}', ignoring override", key, value);
            throw new IllegalStateException("Configuration key '" + key + "' must be numeric, got: " + value, e);
        }
    }

    private static String camelToUpperSnakeCase(String camelCase) {
        return camelCase.replaceAll("([a-z])([A-Z])", "$1_$2").toUpperCase();
    }
}
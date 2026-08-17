package com.samvel.restassured.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;

public final class TestDataLoader {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private TestDataLoader() {
    }

    public static <T> T load(String resourcePath, Class<T> type) {
        try (InputStream inputStream = open(resourcePath)) {
            return OBJECT_MAPPER.readValue(inputStream, type);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load test data file: " + resourcePath, e);
        }
    }

    public static <T> T load(String resourcePath, TypeReference<T> type) {
        try (InputStream inputStream = open(resourcePath)) {
            return OBJECT_MAPPER.readValue(inputStream, type);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load test data file: " + resourcePath, e);
        }
    }

    private static InputStream open(String resourcePath) {
        InputStream inputStream = TestDataLoader.class.getClassLoader().getResourceAsStream(resourcePath);
        if (inputStream == null) {
            throw new IllegalStateException("Test data file not found on classpath: " + resourcePath);
        }
        return inputStream;
    }
}
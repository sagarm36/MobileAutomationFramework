package com.mobile.automation.utils;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mobile.automation.constants.FrameworkConstants;
import com.mobile.automation.exceptions.FrameworkException;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * Reads test data from JSON files in {@code src/test/resources/testdata}.
 *
 * <p>Expected file shape: one key per test case, each holding a list of rows:</p>
 * <pre>{@code
 * {
 *   "loginValid": [
 *     { "username": "user1", "password": "pass1" },
 *     { "username": "user2", "password": "pass2" }
 *   ]
 * }
 * }</pre>
 */
public final class JsonDataReader {

    /** Jackson mapper; thread-safe once configured, so one instance is shared. */
    private static final ObjectMapper MAPPER = new ObjectMapper();

    /** Utility class: not meant to be instantiated. */
    private JsonDataReader() {
    }

    /**
     * Reads all rows stored under one key.
     *
     * @param fileName file name inside the testdata folder, e.g. {@code "settingsData.json"}
     * @param key      top-level key, e.g. {@code "settingsMenus"}
     * @return the rows, each as a field-name -> value map
     * @throws FrameworkException if the file cannot be read/parsed or the key does not exist
     */
    public static List<Map<String, String>> getRows(String fileName, String key) {
        File file = new File(FrameworkConstants.TEST_DATA_DIR, fileName);
        try {
            Map<String, List<Map<String, String>>> all = MAPPER.readValue(file, new TypeReference<>() {
            });
            List<Map<String, String>> rows = all.get(key);
            if (rows == null) {
                throw new FrameworkException("Key '" + key + "' not found in " + file.getName());
            }
            return rows;
        } catch (IOException e) {
            throw new FrameworkException("Unable to read " + file.getAbsolutePath(), e);
        }
    }

    /**
     * Reads rows in the shape a TestNG {@code @DataProvider} returns. The test method then
     * takes a single {@code Map<String, String>} parameter and runs once per row.
     *
     * @param fileName file name inside the testdata folder
     * @param key      top-level key
     * @return one row per invocation, each wrapped as {@code new Object[]{map}}
     * @throws FrameworkException if the file or key cannot be read
     */
    public static Object[][] asDataProvider(String fileName, String key) {
        return toDataProvider(getRows(fileName, key));
    }

    /**
     * Converts a list of rows into TestNG data-provider format. Shared with {@link ExcelUtils}.
     *
     * @param rows data rows
     * @return {@code Object[rows][1]} where each cell holds one row map
     */
    static Object[][] toDataProvider(List<Map<String, String>> rows) {
        Object[][] data = new Object[rows.size()][1];
        for (int i = 0; i < rows.size(); i++) {
            data[i][0] = rows.get(i);
        }
        return data;
    }
}

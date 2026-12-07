package com.mobile.automation.enums;

import com.mobile.automation.exceptions.FrameworkException;

/**
 * Mobile platforms the framework can drive.
 */
public enum PlatformType {

    /** Android device or emulator, automated through the UiAutomator2 driver. */
    ANDROID,

    /** iOS device or simulator, automated through the XCUITest driver (macOS host required). */
    IOS;

    /**
     * Converts a text value (from testng.xml or config.properties) into a platform.
     *
     * @param value {@code "android"} or {@code "ios"}, case-insensitive; blank defaults to Android
     * @return the matching platform
     * @throws FrameworkException if the value is not a supported platform
     */
    public static PlatformType from(String value) {
        if (value == null || value.isBlank()) {
            return ANDROID;
        }
        try {
            return PlatformType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new FrameworkException("Unsupported platform: " + value + " (use android or ios)");
        }
    }
}

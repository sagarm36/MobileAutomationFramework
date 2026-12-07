package com.mobile.automation.driver;

import com.mobile.automation.config.ConfigReader;
import com.mobile.automation.enums.PlatformType;

/**
 * Immutable description of the device one test thread runs on.
 *
 * <p>Values come from the {@code <parameter>} tags of the current {@code <test>} in testng.xml.
 * Any parameter left blank falls back to config.properties (or a {@code -D} override),
 * so the same class works for both single-device and parallel multi-device runs.</p>
 *
 * @param platform        {@link PlatformType#ANDROID} or {@link PlatformType#IOS}
 * @param deviceName      friendly name; also shown as the "device" in the Extent report
 * @param udid            device serial from {@code adb devices} / {@code xcrun simctl list};
 *                        must be unique per parallel device
 * @param platformVersion OS version, optional (blank lets Appium pick the connected device)
 * @param systemPort      Android: UiAutomator2 server port. iOS: WebDriverAgent local port.
 *                        Must be unique per parallel device (e.g. 8200, 8201, ...)
 */
public record DeviceConfig(PlatformType platform,
                           String deviceName,
                           String udid,
                           String platformVersion,
                           int systemPort) {

    /**
     * Builds a DeviceConfig from raw testng.xml parameter values, filling blanks from config.
     *
     * @param platform        platform parameter, falls back to {@code platform}
     * @param deviceName      deviceName parameter, falls back to {@code device.name}
     * @param udid            udid parameter, falls back to {@code device.udid}
     * @param platformVersion platformVersion parameter, falls back to {@code platform.version}
     * @param systemPort      systemPort parameter, falls back to {@code system.port} (default 8200)
     * @return a fully resolved device configuration
     * @throws NumberFormatException if the resolved system port is not a number
     */
    public static DeviceConfig of(String platform, String deviceName, String udid,
                                  String platformVersion, String systemPort) {
        return new DeviceConfig(
                PlatformType.from(firstNonBlank(platform, ConfigReader.get("platform"))),
                firstNonBlank(deviceName, ConfigReader.get("device.name")),
                firstNonBlank(udid, ConfigReader.get("device.udid")),
                firstNonBlank(platformVersion, ConfigReader.get("platform.version")),
                Integer.parseInt(firstNonBlank(systemPort, ConfigReader.get("system.port", "8200"))));
    }

    /**
     * Picks the testng.xml value when present, otherwise the config value.
     *
     * @param primary  value from testng.xml (may be blank)
     * @param fallback value from config.properties (may be null)
     * @return {@code primary} trimmed if non-blank, otherwise {@code fallback}
     */
    private static String firstNonBlank(String primary, String fallback) {
        return ConfigReader.isBlank(primary) ? fallback : primary.trim();
    }
}

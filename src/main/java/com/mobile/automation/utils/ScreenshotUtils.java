package com.mobile.automation.utils;

import com.mobile.automation.constants.FrameworkConstants;
import com.mobile.automation.driver.DriverManager;
import org.apache.commons.io.FileUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.openqa.selenium.OutputType;

import java.io.File;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Captures screenshots from the current thread's device.
 *
 * <p>Methods never throw: if the driver is missing or the device does not respond, they log
 * a warning and return {@code null}, so a screenshot problem never hides the real test failure.</p>
 */
public final class ScreenshotUtils {

    private static final Logger LOG = LogManager.getLogger(ScreenshotUtils.class);

    /** Utility class: not meant to be instantiated. */
    private ScreenshotUtils() {
    }

    /**
     * Takes a screenshot as a base64 string. This is what the Extent report embeds, which keeps
     * the HTML report a single self-contained file that can be shared or archived.
     *
     * @return base64-encoded PNG, or {@code null} if there is no driver or the capture failed
     */
    public static String getBase64() {
        if (!DriverManager.hasDriver()) {
            return null;
        }
        try {
            return DriverManager.getDriver().getScreenshotAs(OutputType.BASE64);
        } catch (Exception e) {
            LOG.warn("Could not capture screenshot: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Saves a screenshot as a PNG file under {@code reports/screenshots}.
     * Use it when you need the image outside the report (e.g. to attach to a bug).
     *
     * @param name base file name; characters other than letters, digits, {@code _} and {@code -}
     *             are replaced, and a timestamp is appended so files never overwrite each other
     * @return absolute path of the saved file, or {@code null} if there is no driver or saving failed
     */
    public static String saveToFile(String name) {
        if (!DriverManager.hasDriver()) {
            return null;
        }
        try {
            File src = DriverManager.getDriver().getScreenshotAs(OutputType.FILE);
            String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss_SSS"));
            File dest = new File(FrameworkConstants.SCREENSHOTS_DIR, name.replaceAll("[^a-zA-Z0-9_-]", "_") + "_" + ts + ".png");
            FileUtils.copyFile(src, dest);
            return dest.getAbsolutePath();
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not save screenshot: {}", e.getMessage());
            return null;
        }
    }
}

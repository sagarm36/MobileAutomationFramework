package com.mobile.automation.constants;

import java.io.File;
import java.time.Duration;

/**
 * Fixed values used across the framework: output folders, test data location and wait settings.
 * Values that change per run (device, server URL, timeouts) belong in config.properties instead.
 */
public final class FrameworkConstants {

    /** Utility class: not meant to be instantiated. */
    private FrameworkConstants() {
    }

    /** Project root folder (the directory Maven/IDE runs from). */
    public static final String PROJECT_DIR = System.getProperty("user.dir");

    /** Folder where Extent HTML reports are written: {@code <project>/reports}. */
    public static final String REPORTS_DIR = PROJECT_DIR + File.separator + "reports";

    /** Folder for PNG screenshots saved with {@code ScreenshotUtils.saveToFile}. */
    public static final String SCREENSHOTS_DIR = REPORTS_DIR + File.separator + "screenshots";

    /** Folder holding JSON / Excel test data: {@code src/test/resources/testdata}. */
    public static final String TEST_DATA_DIR = PROJECT_DIR + File.separator + "src" + File.separator + "test"
            + File.separator + "resources" + File.separator + "testdata";

    /**
     * Implicit wait applied to every session. Kept at zero on purpose: mixing implicit and
     * explicit waits causes unpredictable delays, so the framework uses explicit waits only.
     */
    public static final Duration DEFAULT_IMPLICIT_WAIT = Duration.ZERO;

    /** How often explicit waits re-check their condition. */
    public static final Duration POLLING_INTERVAL = Duration.ofMillis(500);
}

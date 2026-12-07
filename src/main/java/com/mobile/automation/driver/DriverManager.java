package com.mobile.automation.driver;

import com.mobile.automation.exceptions.FrameworkException;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.ios.IOSDriver;

/**
 * Stores the Appium driver (and its device) per thread.
 *
 * <p>In a parallel run every TestNG thread talks to a different device. Keeping the driver in a
 * {@link ThreadLocal} means page objects simply call {@link #getDriver()} and always get the
 * driver for their own device, with no driver passed around between classes.</p>
 */
public final class DriverManager {

    /** Driver owned by the current thread. */
    private static final ThreadLocal<AppiumDriver> DRIVER = new ThreadLocal<>();

    /** Device configuration the current thread's driver was created with. */
    private static final ThreadLocal<DeviceConfig> DEVICE = new ThreadLocal<>();

    /** Utility class: not meant to be instantiated. */
    private DriverManager() {
    }

    /**
     * Returns the driver of the current thread.
     *
     * @return the active Appium driver
     * @throws FrameworkException if no session was started on this thread
     *                            (usually {@code BaseTest.setUp} failed or was not run)
     */
    public static AppiumDriver getDriver() {
        AppiumDriver driver = DRIVER.get();
        if (driver == null) {
            throw new FrameworkException("Driver is not initialised for thread " + Thread.currentThread().getName());
        }
        return driver;
    }

    /**
     * Tells whether the current thread has an active driver. Used by screenshot/report code
     * that must not fail when the session was never created.
     *
     * @return {@code true} if a driver exists for this thread
     */
    public static boolean hasDriver() {
        return DRIVER.get() != null;
    }

    /**
     * Returns the current driver cast to {@link AndroidDriver} for Android-only commands
     * (e.g. {@code startActivity}, {@code pressKey}).
     *
     * @return the Android driver
     * @throws ClassCastException if the current session is iOS
     */
    public static AndroidDriver getAndroidDriver() {
        return (AndroidDriver) getDriver();
    }

    /**
     * Returns the current driver cast to {@link IOSDriver} for iOS-only commands.
     *
     * @return the iOS driver
     * @throws ClassCastException if the current session is Android
     */
    public static IOSDriver getIOSDriver() {
        return (IOSDriver) getDriver();
    }

    /**
     * Returns the device the current thread is running on.
     *
     * @return the device configuration, or {@code null} if no session was started
     */
    public static DeviceConfig getDevice() {
        return DEVICE.get();
    }

    /**
     * Registers a newly created driver for the current thread. Called only by {@link DriverFactory}.
     *
     * @param driver the started session
     * @param device the device it runs on
     */
    static void set(AppiumDriver driver, DeviceConfig device) {
        DRIVER.set(driver);
        DEVICE.set(device);
    }

    /**
     * Ends the Appium session of the current thread and clears the thread-local values.
     * Safe to call when no driver exists. The values are cleared even if {@code quit()} throws,
     * so a broken session never leaks into the next test on the same thread.
     */
    public static void quit() {
        AppiumDriver driver = DRIVER.get();
        try {
            if (driver != null) {
                driver.quit();
            }
        } finally {
            DRIVER.remove();
            DEVICE.remove();
        }
    }
}

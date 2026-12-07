package com.mobile.automation.base;

import com.mobile.automation.driver.DeviceConfig;
import com.mobile.automation.driver.DriverFactory;
import com.mobile.automation.driver.DriverManager;
import com.mobile.automation.listeners.TestListener;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;
import org.testng.annotations.Optional;
import org.testng.annotations.Parameters;

/**
 * Parent class of every test class. Handles the Appium session so tests contain only steps
 * and assertions.
 *
 * <p>A fresh session is started before each test method and closed after it, so tests are
 * independent and can run in any order. Device details come from the {@code <test>} block
 * in testng.xml; with {@code parallel="tests"} each block runs on its own thread and device.</p>
 */
@Listeners(TestListener.class)
public abstract class BaseTest {

    /**
     * Starts an Appium session for the current thread before each test method.
     * Every parameter is optional: a blank or missing value falls back to config.properties,
     * so the same tests also run from the IDE or testng-smoke.xml without device parameters.
     *
     * @param platform        {@code android} or {@code ios}
     * @param deviceName      friendly device name shown in the report
     * @param udid            device serial (unique per parallel device)
     * @param platformVersion OS version, optional
     * @param systemPort      UiAutomator2 / WebDriverAgent port (unique per parallel device)
     * @throws org.openqa.selenium.SessionNotCreatedException if the session cannot be started;
     *                                                        the test is then reported as skipped
     */
    @Parameters({"platform", "deviceName", "udid", "platformVersion", "systemPort"})
    @BeforeMethod(alwaysRun = true)
    public void setUp(@Optional("") String platform,
                      @Optional("") String deviceName,
                      @Optional("") String udid,
                      @Optional("") String platformVersion,
                      @Optional("") String systemPort) {
        DriverFactory.initDriver(DeviceConfig.of(platform, deviceName, udid, platformVersion, systemPort));
    }

    /**
     * Ends the current thread's Appium session after each test method, whether it passed,
     * failed or was skipped ({@code alwaysRun = true}). The failure screenshot is taken
     * earlier by {@code TestListener}, while the session is still open.
     */
    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        DriverManager.quit();
    }
}

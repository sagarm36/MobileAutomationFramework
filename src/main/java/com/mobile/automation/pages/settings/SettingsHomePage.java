package com.mobile.automation.pages.settings;

import com.mobile.automation.pages.BasePage;
import com.mobile.automation.reports.ExtentLogger;
import io.appium.java_client.AppiumBy;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;

/**
 * Sample page object for the home screen of the built-in Android Settings app.
 *
 * <p>Settings exists on every emulator, so this page lets you verify the framework
 * (sessions, parallel runs, reporting) before wiring in your own app. Replace it with
 * page objects for your app when you're ready.</p>
 */
public class SettingsHomePage extends BasePage {

    /** The main scrollable list of settings categories. */
    private final By settingsList = AppiumBy.androidUIAutomator("new UiSelector().scrollable(true)");

    /**
     * Checks that the Settings home screen is shown.
     *
     * @return {@code true} if the settings list became visible within the explicit wait
     */
    public boolean isLoaded() {
        boolean loaded = isDisplayed(settingsList);
        ExtentLogger.info("Settings home loaded: " + loaded);
        return loaded;
    }

    /**
     * Scrolls the list looking for a menu entry.
     *
     * @param menuText full or partial menu title, e.g. {@code "Display"}
     * @return {@code true} if a matching entry exists
     */
    public boolean isMenuPresent(String menuText) {
        try {
            // Waited: this is often the first call after launch, before the list has rendered
            waitForAndroidText(menuText);
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    /**
     * Scrolls to a menu entry and opens it.
     *
     * @param menuText full or partial menu title, e.g. {@code "About"}
     * @return the opened sub-screen
     * @throws TimeoutException if the entry is not found within the explicit wait
     */
    public SettingsDetailPage openMenu(String menuText) {
        waitForAndroidText(menuText).click();
        ExtentLogger.info("Opened menu <b>" + menuText + "</b>");
        return new SettingsDetailPage();
    }
}

package com.mobile.automation.pages.settings;

import com.mobile.automation.pages.BasePage;
import com.mobile.automation.reports.ExtentLogger;
import org.openqa.selenium.TimeoutException;

/**
 * Sample page object for any Settings sub-screen (Display, About, Network ...),
 * opened from {@link SettingsHomePage#openMenu(String)}. Android only.
 */
public class SettingsDetailPage extends BasePage {

    /**
     * Checks that some text is on the screen, scrolling the list if needed. Returns as soon as
     * the text is found; waits up to the explicit wait only when it is missing.
     *
     * @param text full or partial text to look for, case-sensitive
     * @return {@code true} if the text is found
     */
    public boolean containsText(String text) {
        boolean found;
        try {
            waitForAndroidText(text);
            found = true;
        } catch (TimeoutException e) {
            found = false;
        }
        ExtentLogger.info("Text '" + text + "' present on screen: " + found);
        return found;
    }

    /**
     * Presses the system Back button to return to the Settings home screen.
     *
     * @return the Settings home page
     */
    public SettingsHomePage goBack() {
        driver.navigate().back();
        return new SettingsHomePage();
    }
}

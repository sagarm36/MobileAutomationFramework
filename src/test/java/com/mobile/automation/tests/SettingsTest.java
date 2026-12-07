package com.mobile.automation.tests;

import com.mobile.automation.base.BaseTest;
import com.mobile.automation.dataproviders.TestDataProvider;
import com.mobile.automation.pages.settings.SettingsDetailPage;
import com.mobile.automation.pages.settings.SettingsHomePage;
import com.mobile.automation.reports.ExtentLogger;
import org.testng.Assert;
import org.testng.annotations.Test;

import java.util.Map;

/**
 * Sample tests against the built-in Android Settings app. They show the framework's
 * pattern: tests extend {@link BaseTest}, use page objects for every action, assert with
 * TestNG and log readable steps with {@link ExtentLogger}.
 */
public class SettingsTest extends BaseTest {

    /**
     * Smoke check: the Settings app launches and shows its home screen.
     * Groups: {@code smoke}, {@code regression}.
     */
    @Test(groups = {"smoke", "regression"}, description = "Settings app opens on the home screen")
    public void verifySettingsHomeLoads() {
        SettingsHomePage home = new SettingsHomePage();
        Assert.assertTrue(home.isLoaded(), "Settings home screen did not load");
        ExtentLogger.pass("Settings home screen is displayed", true);
    }

    /**
     * Data-driven check, run once per row of {@code settingsData.json}: the menu exists,
     * opens, and its screen shows the expected text. Group: {@code regression}.
     *
     * @param data one data row with keys {@code menu} (entry to open) and
     *             {@code expectedText} (text that must appear on the opened screen)
     */
    @Test(groups = {"regression"}, dataProvider = "settingsMenus", dataProviderClass = TestDataProvider.class,
            description = "Each Settings menu opens and shows its expected content")
    public void verifySettingsMenu(Map<String, String> data) {
        SettingsHomePage home = new SettingsHomePage();
        Assert.assertTrue(home.isMenuPresent(data.get("menu")), "Menu not found: " + data.get("menu"));

        SettingsDetailPage detail = home.openMenu(data.get("menu"));
        Assert.assertTrue(detail.containsText(data.get("expectedText")),
                "Expected text '" + data.get("expectedText") + "' not shown under " + data.get("menu"));
        ExtentLogger.pass("Menu '" + data.get("menu") + "' shows '" + data.get("expectedText") + "'", true);
    }
}

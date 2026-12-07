package com.mobile.automation.dataproviders;

import com.mobile.automation.utils.JsonDataReader;
import org.testng.annotations.DataProvider;

/**
 * All TestNG data providers in one place, so test data sources are easy to find and reuse.
 *
 * <p>Use from a test with
 * {@code @Test(dataProvider = "settingsMenus", dataProviderClass = TestDataProvider.class)}.
 * To read Excel instead of JSON, return {@code ExcelUtils.asDataProvider("testdata.xlsx", "SheetName")}.</p>
 */
public final class TestDataProvider {

    /** Utility class: not meant to be instantiated. */
    private TestDataProvider() {
    }

    /**
     * Settings menus to open and the text each one should show.
     * Source: {@code testdata/settingsData.json}, key {@code settingsMenus}.
     *
     * @return one row per menu; each row is a map with {@code menu} and {@code expectedText}
     */
    @DataProvider(name = "settingsMenus")
    public static Object[][] settingsMenus() {
        return JsonDataReader.asDataProvider("settingsData.json", "settingsMenus");
    }
}

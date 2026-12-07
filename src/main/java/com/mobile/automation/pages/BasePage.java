package com.mobile.automation.pages;

import com.mobile.automation.config.ConfigReader;
import com.mobile.automation.constants.FrameworkConstants;
import com.mobile.automation.driver.DriverManager;
import com.mobile.automation.reports.ExtentLogger;
import com.mobile.automation.utils.GestureUtils;
import io.appium.java_client.AppiumBy;
import io.appium.java_client.AppiumDriver;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;
import org.openqa.selenium.support.ui.Wait;

import java.time.Duration;
import java.util.List;

/**
 * Parent class of every page object.
 *
 * <p>Provides waited, report-logged element actions so page objects contain only locators
 * and business methods. Locators are plain {@link By} fields (e.g. {@code AppiumBy.id(...)},
 * {@code AppiumBy.accessibilityId(...)}), which keeps pages thread-safe for parallel runs.</p>
 *
 * <pre>{@code
 * public class LoginPage extends BasePage {
 *     private final By loginBtn = AppiumBy.accessibilityId("login");
 *     public HomePage login() { click(loginBtn, "Login button"); return new HomePage(); }
 * }
 * }</pre>
 */
public abstract class BasePage {

    /** Driver of the current thread, available to subclasses for custom commands. */
    protected final AppiumDriver driver;

    /** Explicit wait with timeout {@code explicit.wait} seconds (default 20). */
    private final Wait<AppiumDriver> wait;

    /**
     * Binds the page to the current thread's driver and prepares the explicit wait.
     * The wait ignores "not found yet" and "stale element" errors while polling.
     *
     * @throws com.mobile.automation.exceptions.FrameworkException if no session is active on this thread
     */
    protected BasePage() {
        this.driver = DriverManager.getDriver();
        this.wait = new FluentWait<>(driver)
                .withTimeout(Duration.ofSeconds(ConfigReader.getInt("explicit.wait", 20)))
                .pollingEvery(FrameworkConstants.POLLING_INTERVAL)
                .ignoring(NoSuchElementException.class)
                .ignoring(StaleElementReferenceException.class);
    }

    /**
     * Waits until the element is present and visible.
     *
     * @param locator element locator
     * @return the visible element
     * @throws TimeoutException if it is not visible within the explicit wait
     */
    protected WebElement waitForVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    /**
     * Waits until the element is visible and enabled.
     *
     * @param locator element locator
     * @return the clickable element
     * @throws TimeoutException if it is not clickable within the explicit wait
     */
    protected WebElement waitForClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    /**
     * Waits for the element to be clickable, taps it and logs the step.
     *
     * @param locator     element locator
     * @param elementName readable name used in the report, e.g. {@code "Login button"}
     * @throws TimeoutException if the element is not clickable in time
     */
    protected void click(By locator, String elementName) {
        waitForClickable(locator).click();
        ExtentLogger.info("Clicked on <b>" + elementName + "</b>");
    }

    /**
     * Waits for a text field, clears it, types the text and logs the step.
     * For passwords, pass a masked value in your own log instead of calling this with real secrets.
     *
     * @param locator     input field locator
     * @param text        text to type
     * @param elementName readable name used in the report, e.g. {@code "Username field"}
     * @throws TimeoutException if the field is not visible in time
     */
    protected void type(By locator, String text, String elementName) {
        WebElement element = waitForVisible(locator);
        element.clear();
        element.sendKeys(text);
        ExtentLogger.info("Entered <b>" + text + "</b> in " + elementName);
    }

    /**
     * Waits for the element and returns its visible text.
     *
     * @param locator element locator
     * @return the element's text
     * @throws TimeoutException if the element is not visible in time
     */
    protected String getText(By locator) {
        return waitForVisible(locator).getText();
    }

    /**
     * Checks visibility, waiting up to the explicit timeout. Use for elements that should appear;
     * for elements expected to be absent use {@link #isPresentNow(By)} to avoid a long wait.
     *
     * @param locator element locator
     * @return {@code true} if the element became visible in time, {@code false} otherwise
     */
    protected boolean isDisplayed(By locator) {
        try {
            return waitForVisible(locator).isDisplayed();
        } catch (TimeoutException e) {
            return false;
        }
    }

    /**
     * Checks visibility immediately, without waiting.
     *
     * @param locator element locator
     * @return {@code true} if the first matching element exists and is displayed right now
     */
    protected boolean isPresentNow(By locator) {
        List<WebElement> elements = driver.findElements(locator);
        return !elements.isEmpty() && elements.get(0).isDisplayed();
    }

    /**
     * Swipes up until the element is on screen. Works on Android and iOS.
     *
     * @param locator   element to bring into view
     * @param maxSwipes maximum number of swipes before giving up
     * @return the element once visible
     * @throws NoSuchElementException if it is still not visible after {@code maxSwipes} swipes
     */
    protected WebElement scrollTo(By locator, int maxSwipes) {
        for (int i = 0; i <= maxSwipes; i++) {
            if (isPresentNow(locator)) {
                return driver.findElement(locator);
            }
            GestureUtils.swipe(GestureUtils.Direction.UP);
        }
        throw new NoSuchElementException("Element not found after " + maxSwipes + " swipes: " + locator);
    }

    /**
     * Android only: scrolls the first scrollable container until an element whose text
     * contains the given value is visible (UiAutomator {@code UiScrollable}). Faster and more
     * reliable than repeated swipes on long Android lists.
     *
     * @param text text (or part of it) to look for, case-sensitive
     * @return the matching element
     * @throws NoSuchElementException if no matching element is found
     */
    protected WebElement androidScrollToText(String text) {
        return driver.findElement(AppiumBy.androidUIAutomator(
                "new UiScrollable(new UiSelector().scrollable(true).instance(0))"
                        + ".scrollIntoView(new UiSelector().textContains(\"" + escapeUiAutomator(text) + "\").instance(0))"));
    }

    /**
     * Android only: like {@link #androidScrollToText(String)}, but keeps retrying for up to the
     * explicit wait. Use it right after navigation, when the screen may still be loading.
     * {@code scrollIntoView} starts from the top of the list each time, so retries are safe.
     *
     * @param text text (or part of it) to look for, case-sensitive
     * @return the matching element
     * @throws TimeoutException if no matching element is found within the explicit wait
     */
    protected WebElement waitForAndroidText(String text) {
        return wait.until(d -> androidScrollToText(text));
    }

    /**
     * Escapes a value for use inside a double-quoted UiAutomator string literal.
     *
     * @param text raw text
     * @return text with backslashes and double quotes escaped
     */
    private static String escapeUiAutomator(String text) {
        return text.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /**
     * Returns the current screen's UI hierarchy as XML. Handy for debugging locators.
     *
     * @return page source XML
     */
    public String getPageSource() {
        return driver.getPageSource();
    }
}

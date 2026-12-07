package com.mobile.automation.utils;

import com.mobile.automation.driver.DriverManager;
import io.appium.java_client.AppiumDriver;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.Point;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.PointerInput;
import org.openqa.selenium.interactions.Sequence;

import java.time.Duration;
import java.util.List;

/**
 * Touch gestures (swipe, tap, long press) that work on both Android and iOS.
 *
 * <p>Built on W3C Actions ({@link PointerInput} + {@link Sequence}), the standard
 * replacement for the removed {@code TouchAction} / {@code MultiTouchAction} APIs.
 * All coordinates are screen pixels from the top-left corner.</p>
 */
public final class GestureUtils {

    /**
     * Direction the finger moves. {@link #UP} moves the content up, which scrolls
     * <i>down</i> the page (like reading further down a list).
     */
    public enum Direction { UP, DOWN, LEFT, RIGHT }

    /** Utility class: not meant to be instantiated. */
    private GestureUtils() {
    }

    /**
     * Swipes across the middle of the screen, covering 25-75% of the height
     * (vertical) or 15-85% of the width (horizontal), which avoids system edge gestures.
     *
     * @param direction direction the finger moves
     */
    public static void swipe(Direction direction) {
        Dimension size = driver().manage().window().getSize();
        int midX = size.width / 2;
        int midY = size.height / 2;
        int top = (int) (size.height * 0.25);
        int bottom = (int) (size.height * 0.75);
        int left = (int) (size.width * 0.15);
        int right = (int) (size.width * 0.85);

        switch (direction) {
            case UP -> swipe(new Point(midX, bottom), new Point(midX, top));
            case DOWN -> swipe(new Point(midX, top), new Point(midX, bottom));
            case LEFT -> swipe(new Point(right, midY), new Point(left, midY));
            case RIGHT -> swipe(new Point(left, midY), new Point(right, midY));
        }
    }

    /**
     * Swipes between two exact points: press at {@code start}, move for 600 ms, release at {@code end}.
     *
     * @param start where the finger touches down
     * @param end   where the finger lifts off
     */
    public static void swipe(Point start, Point end) {
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence swipe = new Sequence(finger, 1)
                .addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), start.getX(), start.getY()))
                .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                .addAction(finger.createPointerMove(Duration.ofMillis(600), PointerInput.Origin.viewport(), end.getX(), end.getY()))
                .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
        driver().perform(List.of(swipe));
    }

    /**
     * Taps a screen coordinate. Useful for elements without a usable locator
     * (canvas, maps, custom views); prefer {@code element.click()} otherwise.
     *
     * @param point screen coordinate to tap
     */
    public static void tap(Point point) {
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence tap = new Sequence(finger, 1)
                .addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), point.getX(), point.getY()))
                .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
        driver().perform(List.of(tap));
    }

    /**
     * Presses and holds the centre of an element, e.g. to open a context menu or start drag mode.
     *
     * @param element element to press
     * @param hold    how long to keep the finger down (typically 1-2 seconds)
     */
    public static void longPress(WebElement element, Duration hold) {
        Point center = center(element);
        PointerInput finger = new PointerInput(PointerInput.Kind.TOUCH, "finger");
        Sequence press = new Sequence(finger, 1)
                .addAction(finger.createPointerMove(Duration.ZERO, PointerInput.Origin.viewport(), center.getX(), center.getY()))
                .addAction(finger.createPointerDown(PointerInput.MouseButton.LEFT.asArg()))
                .addAction(finger.createPointerMove(hold, PointerInput.Origin.viewport(), center.getX(), center.getY()))
                .addAction(finger.createPointerUp(PointerInput.MouseButton.LEFT.asArg()));
        driver().perform(List.of(press));
    }

    /**
     * Calculates the centre point of an element on screen.
     *
     * @param element element to measure
     * @return centre coordinate in screen pixels
     */
    private static Point center(WebElement element) {
        Point loc = element.getLocation();
        Dimension size = element.getSize();
        return new Point(loc.getX() + size.getWidth() / 2, loc.getY() + size.getHeight() / 2);
    }

    /**
     * Shortcut to the current thread's driver.
     *
     * @return the active Appium driver
     */
    private static AppiumDriver driver() {
        return DriverManager.getDriver();
    }
}

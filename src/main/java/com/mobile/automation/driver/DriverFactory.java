package com.mobile.automation.driver;

import com.mobile.automation.config.ConfigReader;
import com.mobile.automation.constants.FrameworkConstants;
import com.mobile.automation.exceptions.FrameworkException;
import com.mobile.automation.server.AppiumServerManager;
import io.appium.java_client.AppiumDriver;
import io.appium.java_client.android.AndroidDriver;
import io.appium.java_client.android.options.UiAutomator2Options;
import io.appium.java_client.ios.IOSDriver;
import io.appium.java_client.ios.options.XCUITestOptions;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.openqa.selenium.SessionNotCreatedException;

import java.io.File;
import java.io.IOException;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.function.Consumer;

/**
 * Creates Appium sessions.
 *
 * <p>Builds the capabilities for Android (UiAutomator2) or iOS (XCUITest) from a
 * {@link DeviceConfig} plus config.properties, starts the session and registers it in
 * {@link DriverManager} for the current thread.</p>
 */
public final class DriverFactory {

    private static final Logger LOG = LogManager.getLogger(DriverFactory.class);

    /** Utility class: not meant to be instantiated. */
    private DriverFactory() {
    }

    /**
     * Starts a new Appium session on the given device and stores it for the current thread.
     *
     * @param device device to run on (platform, udid, ports ...)
     * @return the started driver (also available afterwards via {@link DriverManager#getDriver()})
     * @throws org.openqa.selenium.SessionNotCreatedException if Appium cannot start the session
     *                                                        (server down, device offline, wrong app path ...)
     */
    public static AppiumDriver initDriver(DeviceConfig device) {
        URL serverUrl = serverUrl();
        LOG.info("Starting {} session on '{}' (udid={}) via {}", device.platform(), device.deviceName(), device.udid(), serverUrl);

        AppiumDriver driver;
        try {
            driver = switch (device.platform()) {
                case ANDROID -> new AndroidDriver(serverUrl, androidOptions(device));
                case IOS -> new IOSDriver(serverUrl, iosOptions(device));
            };
        } catch (SessionNotCreatedException e) {
            // Selenium reports an unreachable server as "SessionNotCreatedException ... null"; say what is actually wrong
            if (!isServerReachable(serverUrl)) {
                throw new FrameworkException("Appium server is not reachable at " + serverUrl
                        + ". Start it with 'appium' or set appium.server.start=true in config.properties.", e);
            }
            throw e;
        }
        driver.manage().timeouts().implicitlyWait(FrameworkConstants.DEFAULT_IMPLICIT_WAIT);
        DriverManager.set(driver, device);
        return driver;
    }

    /**
     * Builds Android capabilities.
     *
     * <p>Each parallel device gets unique ports: {@code systemPort} for UiAutomator2,
     * {@code systemPort + 1000} for chromedriver (webviews) and {@code systemPort + 2000}
     * for MJPEG screen streaming. Sharing any of these between devices breaks parallel runs.</p>
     *
     * <p>The app is taken from {@code android.app.path} (install from file) and/or
     * {@code android.app.package} + {@code android.app.activity} (launch an installed app).</p>
     *
     * @param device target device
     * @return UiAutomator2 options ready for {@link AndroidDriver}
     */
    private static UiAutomator2Options androidOptions(DeviceConfig device) {
        UiAutomator2Options options = new UiAutomator2Options()
                .setDeviceName(device.deviceName())
                .setSystemPort(device.systemPort())
                .setNoReset(ConfigReader.getBoolean("no.reset", false))
                .setAutoGrantPermissions(true)
                .setNewCommandTimeout(Duration.ofSeconds(ConfigReader.getInt("new.command.timeout", 300)))
                .setUiautomator2ServerInstallTimeout(Duration.ofSeconds(90));

        // Unique ports per device are required for parallel runs
        options.setCapability("appium:chromedriverPort", device.systemPort() + 1000);
        options.setCapability("appium:mjpegServerPort", device.systemPort() + 2000);

        setIfPresent(device.udid(), options::setUdid);
        setIfPresent(device.platformVersion(), options::setPlatformVersion);

        String app = ConfigReader.get("android.app.path");
        if (!ConfigReader.isBlank(app)) {
            options.setApp(resolveAppPath(app));
        }
        setIfPresent(ConfigReader.get("android.app.package"), options::setAppPackage);
        setIfPresent(ConfigReader.get("android.app.activity"), options::setAppActivity);
        return options;
    }

    /**
     * Builds iOS capabilities. {@code systemPort} is used as the WebDriverAgent local port and
     * {@code systemPort + 2000} as the MJPEG port; both must be unique per parallel device. The app comes from {@code ios.app.path}
     * (.app/.ipa) and/or {@code ios.bundle.id} (an installed app).
     *
     * @param device target device or simulator
     * @return XCUITest options ready for {@link IOSDriver}
     */
    private static XCUITestOptions iosOptions(DeviceConfig device) {
        XCUITestOptions options = new XCUITestOptions()
                .setDeviceName(device.deviceName())
                .setWdaLocalPort(device.systemPort())
                .setNoReset(ConfigReader.getBoolean("no.reset", false))
                .setAutoAcceptAlerts(true)
                .setNewCommandTimeout(Duration.ofSeconds(ConfigReader.getInt("new.command.timeout", 300)));

        // Like Android: the MJPEG streaming port must also differ per parallel device
        options.setCapability("appium:mjpegServerPort", device.systemPort() + 2000);

        setIfPresent(device.udid(), options::setUdid);
        setIfPresent(device.platformVersion(), options::setPlatformVersion);

        String app = ConfigReader.get("ios.app.path");
        if (!ConfigReader.isBlank(app)) {
            options.setApp(resolveAppPath(app));
        }
        setIfPresent(ConfigReader.get("ios.bundle.id"), options::setBundleId);
        return options;
    }

    /**
     * Chooses which Appium server to connect to: the one the framework started itself
     * (when {@code appium.server.start=true}), otherwise {@code appium.server.url}.
     *
     * @return Appium server URL
     * @throws FrameworkException if {@code appium.server.url} is not a valid URL
     */
    private static URL serverUrl() {
        if (AppiumServerManager.isRunning()) {
            return AppiumServerManager.getUrl();
        }
        try {
            return URI.create(ConfigReader.get("appium.server.url", "http://127.0.0.1:4723")).toURL();
        } catch (MalformedURLException | IllegalArgumentException e) {
            throw new FrameworkException("Invalid appium.server.url", e);
        }
    }

    /**
     * Checks whether an Appium server answers on {@code <serverUrl>/status}.
     *
     * @param serverUrl Appium server base URL
     * @return {@code true} if the server returned HTTP 200 within 5 seconds
     */
    private static boolean isServerReachable(URL serverUrl) {
        String base = serverUrl.toString().replaceAll("/+$", "");
        try (HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            HttpRequest request = HttpRequest.newBuilder(URI.create(base + "/status"))
                    .timeout(Duration.ofSeconds(5)).GET().build();
            return client.send(request, HttpResponse.BodyHandlers.discarding()).statusCode() == 200;
        } catch (IOException e) {
            return false;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /**
     * Turns the configured app location into something Appium accepts.
     *
     * @param app absolute path, http(s) URL, or path relative to the project root (e.g. {@code apps/my.apk})
     * @return absolute path or the original URL
     * @throws FrameworkException if a relative path does not point to an existing file
     */
    private static String resolveAppPath(String app) {
        if (app.startsWith("http") || new File(app).isAbsolute()) {
            return app;
        }
        File file = new File(FrameworkConstants.PROJECT_DIR, app);
        if (!file.exists()) {
            throw new FrameworkException("App file not found: " + file.getAbsolutePath());
        }
        return file.getAbsolutePath();
    }

    /**
     * Applies a capability only when it has a value, so blank config entries are not sent to Appium.
     *
     * @param value  capability value (may be blank)
     * @param setter options method to call, e.g. {@code options::setUdid}
     */
    private static void setIfPresent(String value, Consumer<String> setter) {
        if (!ConfigReader.isBlank(value)) {
            setter.accept(value);
        }
    }
}

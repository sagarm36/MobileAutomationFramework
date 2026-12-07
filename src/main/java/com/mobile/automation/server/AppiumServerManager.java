package com.mobile.automation.server;

import com.mobile.automation.config.ConfigReader;
import io.appium.java_client.service.local.AppiumDriverLocalService;
import io.appium.java_client.service.local.AppiumServiceBuilder;
import io.appium.java_client.service.local.flags.GeneralServerFlag;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.net.URL;

/**
 * Optionally starts and stops a local Appium server around the whole suite.
 *
 * <p>Enabled with {@code appium.server.start=true}; otherwise the framework connects to the
 * server at {@code appium.server.url}. One server can serve many parallel sessions as long as
 * every device has its own udid and ports. Called from {@code TestListener} on suite start/finish.</p>
 */
public final class AppiumServerManager {

    private static final Logger LOG = LogManager.getLogger(AppiumServerManager.class);

    /** The local server for this JVM, or {@code null} if none was started. */
    private static AppiumDriverLocalService service;

    /** Utility class: not meant to be instantiated. */
    private AppiumServerManager() {
    }

    /**
     * Starts a local Appium server on a free port if {@code appium.server.start=true}.
     * Does nothing when auto-start is off or a server is already running.
     *
     * <p>Optional settings: {@code appium.log.level} (default {@code error}),
     * {@code appium.js.path} and {@code node.path} when Appium/Node cannot be found automatically.</p>
     *
     * @throws io.appium.java_client.service.local.AppiumServerHasNotBeenStartedLocallyException
     *         if the server fails to start
     */
    public static synchronized void start() {
        if (!ConfigReader.getBoolean("appium.server.start", false) || isRunning()) {
            return;
        }
        AppiumServiceBuilder builder = new AppiumServiceBuilder()
                .usingAnyFreePort()
                .withArgument(GeneralServerFlag.LOG_LEVEL, ConfigReader.get("appium.log.level", "error"));

        String appiumJs = ConfigReader.get("appium.js.path");
        if (!ConfigReader.isBlank(appiumJs)) {
            builder.withAppiumJS(new File(appiumJs));
        }
        String nodePath = ConfigReader.get("node.path");
        if (!ConfigReader.isBlank(nodePath)) {
            builder.usingDriverExecutable(new File(nodePath));
        }

        service = AppiumDriverLocalService.buildService(builder);
        service.start();
        LOG.info("Appium server started at {}", service.getUrl());
    }

    /**
     * Stops the local server if this class started one. Safe to call when none is running.
     */
    public static synchronized void stop() {
        if (isRunning()) {
            service.stop();
            LOG.info("Appium server stopped");
        }
    }

    /**
     * Tells whether a framework-started server is up.
     *
     * @return {@code true} if the local server was started and is still running
     */
    public static boolean isRunning() {
        return service != null && service.isRunning();
    }

    /**
     * Returns the URL of the framework-started server. Check {@link #isRunning()} first.
     *
     * @return local server URL, e.g. {@code http://127.0.0.1:52341/}
     */
    public static URL getUrl() {
        return service.getUrl();
    }
}

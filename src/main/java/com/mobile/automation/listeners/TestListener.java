package com.mobile.automation.listeners;

import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.markuputils.ExtentColor;
import com.aventstack.extentreports.markuputils.MarkupHelper;
import com.mobile.automation.reports.ExtentLogger;
import com.mobile.automation.reports.ExtentManager;
import com.mobile.automation.reports.ExtentTestManager;
import com.mobile.automation.server.AppiumServerManager;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.util.Arrays;
import java.util.stream.Collectors;

/**
 * Connects TestNG events to the Extent report and the Appium server lifecycle.
 *
 * <ul>
 *     <li>Suite start: creates the report and (optionally) starts a local Appium server.</li>
 *     <li>Test start: creates a report node tagged with groups, the {@code <test>} name and the device.</li>
 *     <li>Test end: marks the node passed, failed (with screenshot and stack trace) or skipped.</li>
 *     <li>Suite end: writes the HTML report and stops the local server.</li>
 * </ul>
 *
 * <p>Registered on {@code BaseTest} with {@code @Listeners}, so it is active whether tests run
 * from testng.xml, Maven or the IDE.</p>
 */
public class TestListener implements ITestListener, ISuiteListener {

    private static final Logger LOG = LogManager.getLogger(TestListener.class);

    /**
     * Runs once before any test in the suite: initialises the report and starts the
     * local Appium server when {@code appium.server.start=true}.
     *
     * @param suite the suite being started
     */
    @Override
    public void onStart(ISuite suite) {
        LOG.info("Suite '{}' started", suite.getName());
        ExtentManager.getInstance();
        AppiumServerManager.start();
    }

    /**
     * Runs once after all tests: writes the report file and stops the local Appium server.
     *
     * @param suite the suite that finished
     */
    @Override
    public void onFinish(ISuite suite) {
        ExtentManager.flush();
        AppiumServerManager.stop();
        LOG.info("Suite '{}' finished. Report: {}", suite.getName(), ExtentManager.getReportPath());
    }

    /**
     * Creates the report node for a test method. Data-driven runs get their data appended
     * to the name, e.g. {@code verifySettingsMenu [{menu=Display, ...}]}, so every row is
     * identifiable. The device comes from the {@code deviceName} parameter in testng.xml.
     *
     * @param result TestNG information about the test that is starting
     */
    @Override
    public void onTestStart(ITestResult result) {
        String deviceName = result.getTestContext().getCurrentXmlTest().getParameter("deviceName");
        String testName = result.getMethod().getMethodName() + dataSuffix(result);
        ExtentTest test = ExtentTestManager.createTest(testName, result.getMethod().getDescription());

        test.assignCategory(result.getMethod().getGroups());
        test.assignCategory(result.getTestContext().getName());
        if (deviceName != null && !deviceName.isBlank()) {
            test.assignDevice(deviceName);
        }
        LOG.info("START {} [{}]", testName, Thread.currentThread().getName());
    }

    /**
     * Marks the current node as passed with a green label.
     *
     * @param result TestNG information about the passed test
     */
    @Override
    public void onTestSuccess(ITestResult result) {
        LOG.info("PASS {} [{}]", result.getMethod().getMethodName(), Thread.currentThread().getName());
        ExtentTestManager.getTest().log(Status.PASS,
                MarkupHelper.createLabel(result.getMethod().getMethodName() + " PASSED", ExtentColor.GREEN));
        ExtentTestManager.unload();
    }

    /**
     * Marks the current node as failed: adds a screenshot of the screen at the moment of failure
     * (the driver is still open, since {@code @AfterMethod} runs later), the stack trace and a red label.
     *
     * @param result TestNG information about the failed test, including the exception
     */
    @Override
    public void onTestFailure(ITestResult result) {
        LOG.error("FAIL {} [{}]", result.getMethod().getMethodName(), Thread.currentThread().getName(), result.getThrowable());
        if (ExtentTestManager.getTest() == null) {
            ExtentTestManager.createTest(result.getMethod().getMethodName(), result.getMethod().getDescription());
        }
        ExtentLogger.fail("Failure: " + rootMessage(result.getThrowable()));
        ExtentTestManager.getTest().fail(result.getThrowable());
        ExtentTestManager.getTest().log(Status.FAIL,
                MarkupHelper.createLabel(result.getMethod().getMethodName() + " FAILED", ExtentColor.RED));
        ExtentTestManager.unload();
    }

    /**
     * Handles two cases:
     * <ul>
     *     <li>A failed attempt that {@link RetryAnalyzer} will re-run: TestNG reports it as skipped,
     *         so its node is removed and only the retry's outcome stays in the report.</li>
     *     <li>A genuinely skipped test (e.g. {@code @BeforeMethod} failed or a dependency failed):
     *         marked with an orange label and the reason.</li>
     * </ul>
     *
     * @param result TestNG information about the skipped test
     */
    @Override
    public void onTestSkipped(ITestResult result) {
        if (result.wasRetried()) {
            LOG.warn("RETRY {} after failure: {}", result.getMethod().getMethodName(), rootMessage(result.getThrowable()));
            // The retried attempt gets its own node; drop the failed one so the report shows the final result
            ExtentTestManager.removeFromReport();
            return;
        }
        // Without this, a skip caused by a failed @BeforeMethod (e.g. Appium not reachable) is only visible in the HTML report
        LOG.warn("SKIP {} [{}]: {}", result.getMethod().getMethodName(), Thread.currentThread().getName(),
                rootMessage(result.getThrowable()));
        if (ExtentTestManager.getTest() == null) {
            // Skipped before onTestStart (e.g. a failed @BeforeMethod)
            ExtentTestManager.createTest(result.getMethod().getMethodName(), result.getMethod().getDescription());
        }
        ExtentTestManager.getTest().log(Status.SKIP,
                MarkupHelper.createLabel(result.getMethod().getMethodName() + " SKIPPED", ExtentColor.ORANGE));
        if (result.getThrowable() != null) {
            ExtentTestManager.getTest().skip(result.getThrowable());
        }
        ExtentTestManager.unload();
    }

    /**
     * Returns a one-line reason for a failure or skip: the first line of the exception message,
     * which for Selenium/Appium errors leaves out the long build/driver info block.
     *
     * @param throwable the failure cause, may be null
     * @return a short description, or {@code "no reason given"} when there is no exception
     */
    private static String rootMessage(Throwable throwable) {
        if (throwable == null) {
            return "no reason given";
        }
        String message = throwable.getMessage();
        String firstLine = message == null ? "" : message.lines().findFirst().orElse("");
        return throwable.getClass().getSimpleName() + (firstLine.isBlank() ? "" : ": " + firstLine);
    }

    /**
     * Builds the suffix shown after the method name for data-driven tests.
     *
     * @param result the running test
     * @return {@code " [value1, value2]"} for parameterised tests, or an empty string
     */
    private static String dataSuffix(ITestResult result) {
        Object[] params = result.getParameters();
        if (params == null || params.length == 0) {
            return "";
        }
        return " " + Arrays.stream(params).map(String::valueOf).collect(Collectors.joining(", ", "[", "]"));
    }
}

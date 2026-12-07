package com.mobile.automation.listeners;

import com.mobile.automation.config.ConfigReader;
import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

/**
 * Re-runs a failed test to absorb flaky failures (device lag, animations, network).
 *
 * <p>The number of extra attempts comes from {@code retry.count} (default 0 = never retry),
 * e.g. {@code mvn test -Dretry.count=1}. It is attached to every test automatically by
 * {@link AnnotationTransformer}. TestNG creates one instance per test method (and per
 * data-provider row), so each test has its own attempt counter.</p>
 */
public class RetryAnalyzer implements IRetryAnalyzer {

    /** Retries already used for this test. */
    private int attempt = 0;

    /**
     * Called by TestNG after a failure to decide whether to run the test again.
     *
     * @param result the failed test result
     * @return {@code true} to re-run the test, {@code false} to keep the failure
     */
    @Override
    public boolean retry(ITestResult result) {
        int max = ConfigReader.getInt("retry.count", 0);
        if (attempt < max) {
            attempt++;
            return true;
        }
        return false;
    }
}

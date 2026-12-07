package com.mobile.automation.exceptions;

/**
 * Unchecked exception for framework-level problems (missing config, bad test data,
 * driver not initialised, ...), as opposed to assertion failures in the app under test.
 * Being unchecked, it does not force try/catch blocks in tests and page objects.
 */
public class FrameworkException extends RuntimeException {

    /**
     * Creates the exception with a message.
     *
     * @param message what went wrong and, ideally, how to fix it
     */
    public FrameworkException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the underlying cause.
     *
     * @param message what went wrong
     * @param cause   original exception (kept so the full stack trace is reported)
     */
    public FrameworkException(String message, Throwable cause) {
        super(message, cause);
    }
}

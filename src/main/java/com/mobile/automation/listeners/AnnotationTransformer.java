package com.mobile.automation.listeners;

import org.testng.IAnnotationTransformer;
import org.testng.annotations.ITestAnnotation;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/**
 * Adds {@link RetryAnalyzer} to every {@code @Test} at runtime, so individual tests don't need
 * {@code retryAnalyzer = RetryAnalyzer.class}.
 *
 * <p>Annotation transformers must be registered in the suite XML ({@code <listeners>} in
 * testng.xml / testng-smoke.xml); TestNG ignores them in {@code @Listeners}.</p>
 */
public class AnnotationTransformer implements IAnnotationTransformer {

    /**
     * Called by TestNG for every {@code @Test} annotation before the tests run.
     *
     * @param annotation      the {@code @Test} annotation being processed (modifiable)
     * @param testClass       the class, when {@code @Test} is placed on a class; otherwise null
     * @param testConstructor the constructor, when {@code @Test} is placed on one; otherwise null
     * @param testMethod      the test method, when {@code @Test} is placed on a method; otherwise null
     */
    @Override
    @SuppressWarnings("rawtypes")
    public void transform(ITestAnnotation annotation, Class testClass, Constructor testConstructor, Method testMethod) {
        annotation.setRetryAnalyzer(RetryAnalyzer.class);
    }
}

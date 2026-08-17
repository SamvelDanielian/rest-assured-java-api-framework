package com.samvel.restassured.listeners;

import io.qameta.allure.Allure;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;

public class TestListener implements ITestListener {

    private static final Logger log = LoggerFactory.getLogger(TestListener.class);

    @Override
    public void onTestStart(ITestResult result) {
        log.info("Starting test: {}", testName(result));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        log.info("Test passed: {}", testName(result));
    }

    @Override
    public void onTestFailure(ITestResult result) {
        Throwable throwable = result.getThrowable();
        log.error("Test failed: {}", testName(result), throwable);

        if (throwable != null) {
            String diagnostics = "Test: " + testName(result) + System.lineSeparator()
                    + "Failure: " + throwable.getMessage();
            Allure.addAttachment(
                    "Failure diagnostics",
                    "text/plain",
                    new ByteArrayInputStream(diagnostics.getBytes(StandardCharsets.UTF_8)),
                    ".txt"
            );
        }
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        log.warn("Test skipped: {}", testName(result));
    }

    private String testName(ITestResult result) {
        return result.getTestClass().getName() + "#" + result.getMethod().getMethodName();
    }
}
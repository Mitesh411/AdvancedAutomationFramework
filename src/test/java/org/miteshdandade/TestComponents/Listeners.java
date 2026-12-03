package org.miteshdandade.TestComponents;


import java.io.IOException;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.miteshdandade.resources.ExtentReporterNG;
import org.openqa.selenium.WebDriver;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;
import org.testng.SkipException;

import java.util.List;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
public class Listeners extends BaseTest implements ITestListener {
    private static final Logger logger = LogManager.getLogger(Listeners.class);
    ExtentTest test;
    ExtentReports extent = ExtentReporterNG.getReportObject();
    ThreadLocal<ExtentTest> extentTest = new ThreadLocal<ExtentTest>(); //Thread safe
    @Override
    public void onTestStart(ITestResult result) {
        test = extent.createTest(result.getMethod().getMethodName());
        extentTest.set(test);//unique thread id(ErrorValidationTest)->test
        if (FlakinessTracker.getInstance().isQuarantined(result)) {
            String msg = "Test quarantined due to chronic flakiness: " + FlakinessTracker.getTestId(result);
            extentTest.get().log(Status.SKIP, msg);
            throw new SkipException(msg);
        }
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        FlakinessTracker.getInstance().recordOutcome(result, true);
        extentTest.get().log(Status.PASS, "Test Passed");

    }

    @Override
    public void onTestFailure(ITestResult result) {
        FlakinessTracker.getInstance().recordOutcome(result, false);
        extentTest.get().fail(result.getThrowable());//

        WebDriver testDriver = null;
        try {
            Object instance = result.getInstance();
            if (instance instanceof BaseTest) {
                testDriver = ((BaseTest) instance).getDriver();
            }
        } catch (Exception e1) {
            logger.error("Failed to retrieve driver from test class: ", e1);
        }

        if (testDriver != null) {
            try {
                String filePath = getScreenshot(result.getMethod().getMethodName(), testDriver);
                extentTest.get().addScreenCaptureFromPath(filePath, result.getMethod().getMethodName());
            } catch (IOException e) {
                logger.error("Failed to capture screenshot: ", e);
            }
        }


        //Screenshot, Attach to report


    }

    @Override
    public void onTestSkipped(ITestResult result) {

    }

    @Override
    public void onTestFailedButWithinSuccessPercentage(ITestResult result) {

    }

    @Override
    public void onStart(ITestContext context) {

    }

    @Override
    public void onFinish(ITestContext context) {
        FlakinessTracker tracker = FlakinessTracker.getInstance();
        tracker.save();
        List<FlakinessTracker.TestMetrics> topFlaky = tracker.getTopFlakyTests(5);
        if (!topFlaky.isEmpty()) {
            StringBuilder summary = new StringBuilder();
            for (FlakinessTracker.TestMetrics m : topFlaky) {
                if (summary.length() > 0) {
                    summary.append(" | ");
                }
                summary.append(m.testId)
                        .append(" (rate=")
                        .append(String.format("%.0f%%", m.flakinessRate() * 100))
                        .append(", retries=").append(m.retries)
                        .append(", quarantined=").append(m.quarantined).append(")");
            }
            extent.setSystemInfo("Top Flaky Tests", summary.toString());
        }
        extent.flush();

    }

}

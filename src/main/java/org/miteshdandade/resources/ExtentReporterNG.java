package org.miteshdandade.resources;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;

import java.nio.file.Paths;

public class ExtentReporterNG {
    public static ExtentReports getReportObject()
    {
        String path = Paths.get(System.getProperty("user.dir"), "reports", "index.html").toString();
        ExtentSparkReporter reporter = new ExtentSparkReporter(path);
        reporter.config().setReportName(ConfigReader.getOrDefault("reportName", "Web Automation Results"));
        reporter.config().setDocumentTitle(ConfigReader.getOrDefault("reportDocumentTitle", "Test Results"));

        ExtentReports extent = new ExtentReports();
        extent.attachReporter(reporter);
        extent.setSystemInfo("Tester", ConfigReader.getOrDefault("reportTester", System.getProperty("user.name", "QA Automation")));
        return extent;



    }
}

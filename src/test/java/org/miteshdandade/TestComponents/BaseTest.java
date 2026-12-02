package org.miteshdandade.TestComponents;

import org.apache.commons.io.FileUtils;
import org.miteshdandade.data.DataReader;
import org.miteshdandade.pageobjects.LandingPage;
import org.miteshdandade.resources.ConfigReader;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public class BaseTest {

    private static final ThreadLocal<WebDriver> driverThreadLocal = new ThreadLocal<>();
    public LandingPage landingPage;

    public WebDriver getDriver() {
        return driverThreadLocal.get();
    }

    public WebDriver initializeDriver() {
        String browserName = ConfigReader.getOrDefault("browser", "chrome").toLowerCase(Locale.ROOT);
        boolean headless = ConfigReader.getBoolean("headless", false) || browserName.contains("headless");

        WebDriver webDriver;
        if (browserName.contains("chrome")) {
            ChromeOptions options = new ChromeOptions();
            if (headless) {
                options.addArguments("--headless=new", "--no-sandbox", "--disable-dev-shm-usage");
            }
            webDriver = new ChromeDriver(options);
            webDriver.manage().window().setSize(new Dimension(1440, 900));
        } else if (browserName.contains("firefox")) {
            FirefoxOptions options = new FirefoxOptions();
            if (headless) {
                options.addArguments("-headless");
            }
            webDriver = new FirefoxDriver(options);
        } else if (browserName.contains("edge")) {
            EdgeOptions options = new EdgeOptions();
            if (headless) {
                options.addArguments("--headless=new");
            }
            webDriver = new EdgeDriver(options);
        } else {
            throw new IllegalArgumentException("Unsupported browser configured: " + browserName);
        }

        int implicitWaitSeconds = ConfigReader.getInt("implicitWaitSeconds", 10);
        webDriver.manage().timeouts().implicitlyWait(Duration.ofSeconds(implicitWaitSeconds));
        webDriver.manage().window().maximize();
        driverThreadLocal.set(webDriver);
        return webDriver;
    }

    public List<HashMap<String, String>> getJsonDataToMap(String filePath) throws IOException {
        return DataReader.getJsonDataToMap(filePath);
    }

    public String getScreenshot(String testCaseName, WebDriver driver) throws IOException {
        TakesScreenshot ts = (TakesScreenshot) driver;
        File source = ts.getScreenshotAs(OutputType.FILE);
        Path destination = Paths.get(System.getProperty("user.dir"), "reports", testCaseName + ".png");
        FileUtils.copyFile(source, destination.toFile());
        return destination.toString();
    }

    @BeforeMethod(alwaysRun = true)
    public LandingPage launchApplication() throws IOException {
        WebDriver driver = initializeDriver();
        landingPage = new LandingPage(driver);
        landingPage.goTo();
        return landingPage;
    }

    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        WebDriver driver = getDriver();
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                driverThreadLocal.remove();
            }
        }
    }
}

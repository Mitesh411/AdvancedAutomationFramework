# AGENTS.md — Repository Guide for AI Coding Agents

This file provides repository-specific context, architectural conventions, and known guardrails for AI agents working in `AdvancedAutomationFramework`.

## 1. Repository Overview

`AdvancedAutomationFramework` is a **Java 21 / Maven** UI test automation framework built on **Selenium WebDriver 4.54.0** and **TestNG 7.12.0** using the **Page Object Model (POM)**. It currently targets the demo e-commerce application at `https://rahulshettyacademy.com/client`.

## 2. Build & Test Commands

```bash
# Compile main & test sources
mvn test-compile

# Run default tests
mvn test

# Run a specific TestNG suite
mvn test -Dsurefire.suiteXmlFiles=testSuites/testng.xml
mvn test -Dsurefire.suiteXmlFiles=testSuites/Purchase.xml
mvn test -Dsurefire.suiteXmlFiles=testSuites/ErrorValidationTests.xml

# Override browser (chrome | chromeheadless | firefox | edge)
mvn test -Dbrowser=chromeheadless
```

## 3. Architecture & Code Conventions

- **Package Structure (`org.miteshdandade`):**
  - `AbstractComponents/`: Shared base class `AbstractComponent` holding `WebDriver`, `PageFactory.initElements(driver, this)`, `WebDriverWait` helpers, and common header navigation (`goToCartPage()`, `goToOrdersPage()`).
  - `pageobjects/`: All page classes (`LandingPage`, `ProductCatalogue`, `CartPage`, `CheckoutPage`, `ConfirmationPage`, `OrderPage`) **must** extend `AbstractComponent` and return the next page object on navigation transitions.
  - `resources/`: Framework utilities (`ExtentReporterNG`) and `GlobalData.properties`.
  - `TestComponents/`: Test lifecycle & hooks (`BaseTest`, `Listeners`, `Retry`). All TestNG test classes **must** extend `BaseTest`.
  - `data/`: JSON test payloads (`PurchaseOrder.json`) and `DataReader`.
  - `tests/`: TestNG test classes (`SubmitOrderTest`, `ErrorValidationsTest`).

- **Coding Standards:**
  - **No duplicate JSON parsing:** Use `DataReader.getJsonDataToMap(String filePath)` (exposed via `BaseTest.getJsonDataToMap(String)`) for reading JSON test data.
  - **Cross-platform paths:** Prefer `java.nio.file.Paths.get(...)` over hardcoded `"//"` path concatenation when adding new file I/O.
  - **Logging:** Use Log4j2 (`org.apache.logging.log4j.LogManager` / `Logger`) configured in `src/test/resources/log4j2.xml`. Never use `e.printStackTrace()` or `System.out.println` for error reporting.
  - **TestNG Suites:** Any new XML suite in `testSuites/` should include `<listeners><listener class-name="org.miteshdandade.TestComponents.Listeners"/></listeners>` so ExtentReports and failure screenshots are captured.

## 4. Known Issues & Guardrails

Be aware of the following existing state before making or testing changes:

1. **Pre-existing Compile Error in `ErrorValidationsTest.java`:**
   - `ProductNotFoundValidation()` (around lines 40–51) is missing its closing brace `}` before `@Test(groups= {"ErrorHandling"}) public void EmptyCredentialsValidation()`. Compilation will fail until this is fixed.
2. **Parallel Execution & `WebDriver` Thread Safety:**
   - `testSuites/*.xml` specify `parallel="tests"`, but `BaseTest.driver` is currently a plain instance field (not `ThreadLocal<WebDriver>`), and `BaseTest.tearDown()` calls `driver.close()` instead of `driver.quit()`. Do not add concurrent test classes without migrating `driver` to `ThreadLocal<WebDriver>`.
3. **Legacy Driver Paths in `BaseTest.java`:**
   - `initializeDriver()` still sets `webdriver.gecko.driver` to `/Users/rahulshetty//documents//geckodriver` and `webdriver.edge.driver` to `edge.exe`. Prefer Selenium 4's built-in Selenium Manager when modernizing browser setup.
4. **Mixed Wait Strategy:**
   - `BaseTest.initializeDriver()` sets `implicitlyWait(Duration.ofSeconds(10))` while `AbstractComponent` uses explicit `WebDriverWait` (`5s`). Avoid mixing implicit and explicit waits in new page objects.
5. **Starter `Dockerfile`:**
   - The root `Dockerfile` uses `openjdk:21-jdk-slim` (which lacks Maven and a browser binary) and downloads an old `geckodriver v0.26.0`. Do not assume `docker build` works out-of-the-box without updating it.
6. **Credentials & Target URL:**
   - Test credentials in `PurchaseOrder.json` and `tests/*` are for the public demo site only. Never commit real secrets or production credentials.

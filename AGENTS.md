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

# Override browser or environment
mvn test -Dbrowser=chromeheadless -Denv=qa
```

## 3. Architecture & Code Conventions

- **Package Structure (`org.miteshdandade`):**
  - `AbstractComponents/`: Shared base class `AbstractComponent` holding `WebDriver`, `PageFactory.initElements(driver, this)`, configurable `WebDriverWait` helpers (`explicitWaitSeconds`), and common header navigation (`goToCartPage()`, `goToOrdersPage()`).
  - `pageobjects/`: All page classes (`LandingPage`, `ProductCatalogue`, `CartPage`, `CheckoutPage`, `ConfirmationPage`, `OrderPage`) **must** extend `AbstractComponent` and return the next page object on navigation transitions.
  - `resources/`: `ConfigReader` (layered config loader), `ExtentReporterNG`, and `GlobalData.properties`.
  - `TestComponents/`: Test lifecycle & hooks (`BaseTest`, `Listeners`, `Retry`). All TestNG test classes **must** extend `BaseTest`.
  - `data/`: JSON test payloads (`PurchaseOrder.json`) and `DataReader`.
  - `tests/`: TestNG test classes (`SubmitOrderTest`, `ErrorValidationsTest`).

- **Coding Standards:**
  - **Configuration:** Read URLs, browser flags, and timeouts through `ConfigReader` (`GlobalData.properties` -> optional `config-{env}.properties` -> `-D` system properties -> `UPPER_SNAKE_CASE` env vars). Never hardcode environment URLs or driver paths.
  - **Thread-Safe WebDriver:** `BaseTest` manages `WebDriver` via `ThreadLocal<WebDriver>` (`getDriver()`) and cleans up with `driver.quit()` + `remove()` in `tearDown()`. `Listeners` retrieves the driver via `((BaseTest) instance).getDriver()`.
  - **No duplicate JSON parsing:** Use `DataReader.getJsonDataToMap(String filePath)` (exposed via `BaseTest.getJsonDataToMap(String)`) for reading JSON test data.
  - **Cross-platform paths:** Use `java.nio.file.Paths.get(...)` instead of hardcoded `"//"` path concatenation.
  - **Logging:** Use Log4j2 (`org.apache.logging.log4j.LogManager` / `Logger`) configured in `src/test/resources/log4j2.xml`. Never use `e.printStackTrace()` or `System.out.println` for error reporting.
  - **Waits & Error Handling:** Use explicit `WebDriverWait` helpers in `AbstractComponent` (`explicitWaitSeconds`); do **not** add `implicitlyWait` in `BaseTest`. Throw domain-specific exceptions such as `ProductNotFoundException` instead of relying on `NullPointerException`.
  - **Reporting:** `ExtentReporterNG` reads `reportName`, `reportDocumentTitle`, and `reportTester` from `ConfigReader`.
  - **TestNG Suites:** Any new XML suite in `testSuites/` should include `<listeners><listener class-name="org.miteshdandade.TestComponents.Listeners"/></listeners>` so ExtentReports and failure screenshots are captured.

## 4. Known Issues & Guardrails

Be aware of the following existing state before making or testing changes:

1. **Credentials & Target URL:**
   - Test credentials in `PurchaseOrder.json` and `tests/*` are for the public demo site only. Never commit real secrets or production credentials.

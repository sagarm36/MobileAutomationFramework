# Mobile Automation Framework

Hybrid (Page Object Model + data-driven + config-driven) mobile test framework using
**Java 21, Appium java-client 11.1.0, Selenium 4.54.0, TestNG 7.12.0, ExtentReports 5.1.2, Maven**.
Supports Android (UiAutomator2) and iOS (XCUITest), with parallel execution across devices.

## Structure

```
src/main/java/com/mobile/automation
├── config/        ConfigReader        -D property > env var > config.properties
├── constants/     FrameworkConstants
├── driver/        DriverFactory, DriverManager (ThreadLocal), DeviceConfig
├── server/        AppiumServerManager (optional auto-start of local Appium)
├── pages/         BasePage + page objects (sample: settings/)
├── reports/       ExtentManager, ExtentTestManager (ThreadLocal), ExtentLogger
├── listeners/     TestListener (Extent + screenshots), RetryAnalyzer, AnnotationTransformer
├── utils/         JsonDataReader, ExcelUtils, GestureUtils (W3C actions), ScreenshotUtils
└── exceptions/
src/test/java/com/mobile/automation
├── base/          BaseTest (driver per test method, device from testng.xml parameters)
├── dataproviders/ TestDataProvider
└── tests/         SettingsTest (sample)
src/test/resources config.properties, log4j2.xml, testdata/
testng.xml         parallel suite, one <test> per device
testng-smoke.xml   single device, "smoke" group
```

## Prerequisites

- JDK 21+, Maven 3.9+
- Node.js + Appium server (`npm i -g appium`)
- Drivers: `appium driver install uiautomator2` (Android), `appium driver install xcuitest` (iOS, macOS only)
- Android SDK with `ANDROID_HOME` set; emulators/devices visible in `adb devices`

## Run

```bash
appium                                    # start the server (or set appium.server.start=true)

mvn clean test                            # parallel suite (testng.xml)
mvn clean test -DsuiteXmlFile=testng-smoke.xml
mvn clean test -DsuiteXmlFile=testng-smoke.xml -Ddevice.udid=emulator-5554 -Dretry.count=1
```

Report: `reports/ExtentReport_<timestamp>.html` (screenshots embedded as base64). Logs: `logs/automation.log`.

## Parallel execution

`testng.xml` uses `parallel="tests"`. Each `<test>` block is one device and runs on its own thread
with its own driver (ThreadLocal). For each device, set:

| parameter    | rule                                                    |
|--------------|---------------------------------------------------------|
| `udid`       | unique, from `adb devices` / `xcrun simctl list`        |
| `systemPort` | unique (8200, 8201, ...). On iOS it is the wdaLocalPort |

Set `thread-count` to at least the number of `<test>` blocks. Chromedriver and MJPEG ports are derived
from `systemPort`. One Appium server handles all sessions.

> Surefire is pinned to **3.5.6** on purpose: 3.6+ runs TestNG on the JUnit Platform and no longer
> reads `testng.xml` suite files.

## Adding your app

1. In `config.properties` set `android.app.path` (apk) **or** `android.app.package` + `android.app.activity`
   (iOS: `ios.app.path` or `ios.bundle.id`).
2. Create page objects in `pages/` that extend `BasePage` and keep locators as `By` fields:
   ```java
   public class LoginPage extends BasePage {
       private final By username = AppiumBy.accessibilityId("username");
       private final By loginBtn = AppiumBy.id("com.myapp:id/login");

       public HomePage login(String user, String pass) {
           type(username, user, "Username");
           click(loginBtn, "Login button");
           return new HomePage();
       }
   }
   ```
3. Add data to `src/test/resources/testdata/*.json` (or `.xlsx` via `ExcelUtils`), expose it in
   `TestDataProvider`, and write tests extending `BaseTest`.
4. Log steps with `ExtentLogger.info/pass/fail`. Failures get a screenshot automatically.

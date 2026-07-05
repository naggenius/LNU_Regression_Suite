package steps;

import io.cucumber.java.After;
import io.cucumber.java.Before;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.edge.EdgeDriver;
import util.BrowserHelper;
import util.ConfigReader;
import util.ExecutionContext;

public class Hooks {

    public static WebDriver driver;
    private static BrowserHelper browser;
    private static boolean initialized;

    @Before(order = 0)
    public void setUp() {
        initializeBrowserIfNeeded();
    }

    @Before(order = 10)  // Run after setUp()
    public void beforeScenario() {
        initializeBrowserIfNeeded();

        String customerId = ExecutionContext.getCustomerId() != null ?
            ExecutionContext.getCustomerId() : "NOT_SET";
        String fileName = ExecutionContext.getUploadFileName() != null ?
            ExecutionContext.getUploadFileName() : "NOT_SET";

        System.out.println(
                "▶ Executing scenario for Customer ID = "
                        + customerId
                        + ", File = "
                        + fileName
        );

        String appUrl = ConfigReader.get("app.url");
        if (driver != null && appUrl != null && !appUrl.isBlank()) {
            driver.get(appUrl);
        }
    }

    @After(order = 100)  // Run last
    public void afterScenario() {
        String customerId = ExecutionContext.getCustomerId() != null ?
            ExecutionContext.getCustomerId() : "NOT_SET";
        System.out.println(
                "✔ Scenario completed for Customer ID = "
                        + customerId
        );
    }

    public static BrowserHelper browser() {
        return browser;
    }

    private synchronized void initializeBrowserIfNeeded() {
        if (initialized && driver != null && browser != null) {
            return;
        }

        // Spring has already loaded application.properties + active profile via
        // CucumberSpringContextConfig / @SpringBootTest. ConfigReader.get() is live.
        String appUrl = ConfigReader.get("app.url");

        driver = new EdgeDriver();
        driver.manage().window().maximize();
        if (appUrl != null && !appUrl.isBlank()) {
            driver.get(appUrl);
        }

        browser = new BrowserHelper(driver, 30);
        initialized = true;

        System.out.println("✅ Browser launched and application opened");
    }

    // Optional: Uncomment to close browser after all scenarios
    // @AfterAll(order = 1000)
    // public void tearDown() {
    //     if (driver != null) {
    //         driver.quit();
    //     }
    // }
}

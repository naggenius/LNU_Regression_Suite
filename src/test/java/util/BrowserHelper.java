package util;

import java.time.Duration;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Reusable browser interaction helpers.
 * Wraps common Selenium actions with built-in waits and logging.
 */
public class BrowserHelper {

    private final WebDriver driver;
    private final WebDriverWait wait;
    private final JavascriptExecutor js;

    public BrowserHelper(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds));
        this.js = (JavascriptExecutor) driver;
    }

    // --- Wait helpers ---

    public WebElement waitForVisible(By locator) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public WebElement waitForPresent(By locator) {
        return wait.until(ExpectedConditions.presenceOfElementLocated(locator));
    }

    public WebElement waitForClickable(By locator) {
        return wait.until(ExpectedConditions.elementToBeClickable(locator));
    }

    public void waitForInvisible(By locator) {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    public void waitForAttribute(By locator, String attribute, String value) {
        wait.until(driver -> {
            WebElement el = driver.findElement(locator);
            return value.equals(el.getAttribute(attribute));
        });
    }

    // --- Action helpers ---

    public void type(By locator, String text) {
        WebElement el = waitForVisible(locator);
        el.clear();
        el.sendKeys(text);
    }

    public void click(By locator) {
        waitForClickable(locator).click();
    }

    public void jsClick(By locator) {
        WebElement el = waitForClickable(locator);
        js.executeScript("arguments[0].click();", el);
    }

    public void selectByValue(By locator, String value) {
        WebElement el = waitForPresent(locator);
        new Select(el).selectByValue(value);
    }

    public void selectByIndex(By locator, int index) {
        WebElement el = waitForPresent(locator);
        new Select(el).selectByIndex(index);
    }

    public void selectRadio(String name, String value) {
        var radios = driver.findElements(By.cssSelector("input[name='" + name + "']"));
        for (WebElement radio : radios) {
            if (value.equalsIgnoreCase(radio.getAttribute("value"))) {
                js.executeScript("arguments[0].click();", radio);
                return;
            }
        }
    }

    public void scrollTo(WebElement element) {
        js.executeScript("arguments[0].scrollIntoView({behavior:'smooth', block:'start'});", element);
    }

    public void makeVisible(WebElement element) {
        js.executeScript("arguments[0].style.display='block'; arguments[0].style.opacity=1;", element);
    }

    public String getAttribute(By locator, String attribute) {
        return driver.findElement(locator).getAttribute(attribute);
    }

    public boolean isDisplayed(By locator) {
        try {
            return driver.findElement(locator).isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    public boolean hasElements(By locator) {
        return !driver.findElements(locator).isEmpty();
    }

    public WebDriver getDriver() {
        return driver;
    }

    public JavascriptExecutor getJs() {
        return js;
    }
}

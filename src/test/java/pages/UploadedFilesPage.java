package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import util.ConfigReader;

public class UploadedFilesPage {

    private WebDriver driver;
    private String targetFileName;

    public UploadedFilesPage(WebDriver driver) {
        this.driver = driver;
    }

    public UploadedFilesPage(WebDriver driver, String fileName) {
        this.driver = driver;
        this.targetFileName = fileName;
    }

    public void setTargetFileName(String fileName) {
        this.targetFileName = fileName;
    }

    /**
     * View Employees button - Uses dynamic XPath to find row by filename
     * If targetFileName is set, finds the specific file row
     * Otherwise falls back to first row for backward compatibility
     */
    private By viewEmployeesButton() {
        if (targetFileName != null && !targetFileName.isEmpty()) {
            String xpath = "//table[contains(@class,'uploaded-files-table')]" +
                          "//tr[contains(., '" + targetFileName + "')]" +
                          "//button[contains(@class,'uploaded-files-table__view-button')]";
            return By.xpath(xpath);
        } else {
            return By.xpath("//button[contains(@class,'uploaded-files-table__view-button')]");
        }
    }

    public void clickViewEmployees() {
        WebElement btn = driver.findElement(viewEmployeesButton());
        try {
            btn.click();
        } catch (Exception e) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", btn);
        }
    }
}

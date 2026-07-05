package steps;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.openqa.selenium.support.ui.ExpectedConditions;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pages.UploadedFilesPage;
import util.BrowserHelper;
import util.ConfigReader;
import util.ExcelUtils;
import util.ExecutionContext;
import util.TestContext;

/**
 * Step definitions for uploading enrollment files and verifying upload status.
 * Handles file selection, modal interaction, and status polling.
 */
public class FileUploadSteps {

    private BrowserHelper browser() {
        return Hooks.browser();
    }

    // ======================== UPLOAD FILE ========================

    @When("user uploads enrolment file {string}")
    public void user_uploads_enrolment_file(String fileName) {
        BrowserHelper helper = browser();
        String configuredPath = ConfigReader.get("upload.file.path");
        Path path = ExcelUtils.resolveUploadFilePath(fileName, configuredPath);

        String filePath = path.toString();

        // Store the actual uploaded file name for both validation and UI interactions.
        // The UI table row shows the file name, not the first worksheet name.
        ExecutionContext.setUploadFileName(fileName);
        ExecutionContext.setUploadFilePath(filePath);
        TestContext.setUploadedFileName(fileName);
        String uploadBtnId = ConfigReader.get("upload.open.button.id");
        By modalLocator = By.id(ConfigReader.get("upload.modal.container.id"));

        By fileInputLocator = By.id("file-input");

        // Wait for upload button to be enabled, then open modal
        helper.waitForAttribute(By.id(uploadBtnId), "data-upload-enabled", "true");
        try {
            helper.click(By.id(uploadBtnId));
        } catch (Exception e) {
            try {
                System.out.println("[FILE UPLOAD] Click failed, attributes: data-upload-enabled="
                        + helper.getAttribute(By.id(uploadBtnId), "data-upload-enabled")
                        + ", aria-disabled=" + helper.getAttribute(By.id(uploadBtnId), "aria-disabled"));
                String outer = helper.getDriver().findElement(By.id(uploadBtnId)).getAttribute("outerHTML");
                System.out.println("[FILE UPLOAD] outerHTML: "
                        + (outer != null ? outer.substring(0, Math.min(1000, outer.length())) : "null"));
            } catch (Exception ignore) {
                // Best-effort logging only.
            }
            helper.getJs().executeScript("document.getElementById('" + uploadBtnId + "')?.click();");
        }
        helper.waitForVisible(modalLocator);

        // Make hidden file input visible and send file path
        WebElement fileInput = helper.waitForPresent(fileInputLocator);
        helper.makeVisible(fileInput);
        fileInput.sendKeys(filePath);
        log("File selected: " + fileName);

        // Click submit in modal
        helper.jsClick(By.xpath(ConfigReader.get("upload.submit.button.xpath")));

        // Wait for the app to complete upload and close the modal itself.
        // This is non-fatal because some uploads keep the modal visible while processing.
        try {
            helper.waitForInvisible(modalLocator);
            log("Upload modal closed");
        } catch (Exception e) {
            log("Upload modal did not close within timeout; continuing to status polling: " + e.getMessage());
        }
    }

    // ======================== VERIFY STATUS ========================

    @Then("uploaded file should upload with Success status")
    public void uploaded_file_should_upload_with_success_status() throws InterruptedException {
        BrowserHelper helper = browser();
        String fileName = TestContext.getUploadedFileName();

        // Scroll to uploaded files section
        WebElement section = helper.waitForPresent(
            By.xpath(ConfigReader.get("uploaded.files.section.xpath")));
        helper.scrollTo(section);

        // Poll for Success status (up to 5 minutes with page refresh)
        boolean success = pollForSuccessStatus(helper, fileName);

        org.junit.Assert.assertTrue(
                "File [" + fileName + "] did not reach Success status", success);
    }

    // ======================== VIEW EMPLOYEES ========================

    @When("user clicks on View Employees for the uploaded file")
    public void user_clicks_on_view_employees_for_the_uploaded_file() {
        String fileName = TestContext.getUploadedFileName();
        UploadedFilesPage page = new UploadedFilesPage(Hooks.driver, fileName);
        page.clickViewEmployees();

        // Wait for employee table to load
        browser().waitForVisible(By.cssSelector("#employee-table-wrapper > table"));
        log("Employee table displayed for file: " + fileName);
    }

    // ======================== PRIVATE HELPERS ========================

    private boolean pollForSuccessStatus(BrowserHelper helper, String fileName) throws InterruptedException {
        // Use WebDriverWait instead of Thread.sleep and polling
        int timeoutSeconds = 300; // 5 minutes default
        try {
            String configTimeout = ConfigReader.get("upload.status.timeout.seconds");
            if (configTimeout != null && !configTimeout.isEmpty()) {
                timeoutSeconds = Integer.parseInt(configTimeout);
            }
        } catch (Exception e) {
            log("Could not parse timeout config, using default 300 seconds");
        }

        WebDriverWait wait = new WebDriverWait(helper.getDriver(), Duration.ofSeconds(timeoutSeconds));

        try {
            String rowXpath = ConfigReader.get("uploaded.files.table.row.by.filename")
                    .replace("{filename}", fileName);

            // Wait for the file row with Success status
            wait.until(driver -> {
                try {
                    WebElement fileRow = driver.findElement(By.xpath(rowXpath));
                    WebElement statusCell = fileRow.findElement(
                        By.xpath(ConfigReader.get("uploaded.files.table.status.cell")));
                    String status = statusCell.getText().trim();
                    log("Current status for [" + fileName + "]: " + status);
                    return "Success".equalsIgnoreCase(status);
                } catch (Exception e) {
                    return false;
                }
            });

            log("Upload SUCCESS for file: " + fileName);
            return true;

        } catch (Exception e) {
            // Fallback: Try to find by content matching in table
            log("Direct XPath method failed, trying fallback matching approach...");
            try {
                wait.until(driver -> {
                    try {
                        String tbodyXpath = ConfigReader.get("uploaded.files.section.xpath") + "/following::table[1]//tbody";
                        List<WebElement> rows = driver.findElements(By.xpath(tbodyXpath + "/tr"));
                        log("Searching in " + rows.size() + " rows");

                        String execUpload = ExecutionContext.getUploadFileName();
                        String testUpload = TestContext.getUploadedFileName();

                        for (WebElement r : rows) {
                            try {
                                String firstCell = r.findElement(By.xpath("./td[1]")).getText().trim().toLowerCase();
                                
                                boolean match = (fileName != null && firstCell.equals(fileName.toLowerCase())) ||
                                                (execUpload != null && firstCell.contains(execUpload.toLowerCase())) ||
                                                (testUpload != null && firstCell.contains(testUpload.toLowerCase()));

                                if (match) {
                                    WebElement statusCell = r.findElement(By.xpath("./td[2]"));
                                    String status = statusCell.getText().trim();
                                    log("Matched row '" + firstCell + "' — status: " + status);
                                    return "Success".equalsIgnoreCase(status);
                                }
                            } catch (Exception ignored) {
                                // Continue to next row
                            }
                        }
                        return false;
                    } catch (Exception ex) {
                        return false;
                    }
                });

                log("Upload SUCCESS for file: " + fileName + " (via fallback)");
                return true;
            } catch (Exception ex) {
                log("Fallback method also failed: " + ex.getMessage());
                return false;
            }
        }
    }

    private void log(String msg) {
        System.out.println("[FILE UPLOAD] " + msg);
    }
}

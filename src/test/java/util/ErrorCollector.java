package util;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Collects error messages from employee/dependent form fields.
 * Handles tooltips, validation messages, and error icons.
 */
public class ErrorCollector {

    private final WebDriver driver;
    private final BrowserHelper helper;

    public ErrorCollector(WebDriver driver, BrowserHelper helper) {
        this.driver = driver;
        this.helper = helper;
    }

    /**
     * Collect all error messages from the currently visible employee table.
     * Uses row-level error cells and hover-based tooltip extraction.
     *
     * @return Map<normalizedFieldName, errorMessage>
     */
    public Map<String, String> collectErrorMessagesFromForm() {
        Map<String, String> errors = new LinkedHashMap<>();

        try {
            List<WebElement> errorCells = driver.findElements(
                    By.cssSelector("#employee-table-wrapper td.employee-table__cell--error[data-field]"));

            log("Found " + errorCells.size() + " error cells");

            for (WebElement errorCell : errorCells) {
                collectFromCell(errors, errorCell);
            }

        } catch (Exception e) {
            log("Error collecting messages: " + e.getMessage());
        }

        return errors;
    }

    /**
     * Collect errors only for a specific row.
     */
    public Map<String, String> collectErrorMessagesFromRow(WebElement employeeRow) {
        Map<String, String> errors = new LinkedHashMap<>();

        try {
            List<WebElement> errorCells = employeeRow.findElements(
                    By.cssSelector("td.employee-table__cell--error[data-field]"));

            log("Found " + errorCells.size() + " error cells in row");

            for (WebElement errorCell : errorCells) {
                collectFromCell(errors, errorCell);
            }

        } catch (Exception e) {
            log("Error collecting row messages: " + e.getMessage());
        }

        return errors;
    }

    private void collectFromCell(Map<String, String> errors, WebElement errorCell) {
        try {
            String dataField = errorCell.getAttribute("data-field");
            if (dataField == null || dataField.isBlank()) {
                return;
            }

            String normalizedField = DataNormalizer.normalizeFieldName(dataField);
            String errorMessage = findErrorMessage(errorCell, dataField);

            if (errorMessage == null || errorMessage.isBlank()) {
                // hover to trigger tooltip if it only appears on hover
                hoverOverElement(errorCell);
                errorMessage = findErrorMessage(errorCell, dataField);
            }

            if (errorMessage != null && !errorMessage.isBlank()) {
                errors.put(normalizedField, errorMessage.trim());
                log("Error found - Field: " + dataField + " (normalized=" + normalizedField + "), Message: " + errorMessage);
            }
        } catch (Exception e) {
            log("Failed to extract error from cell: " + e.getMessage());
        }
    }

    /**
     * Find error message for a specific field.
     * Checks: title attribute, tooltip, validation message, aria-label
     */
    private String findErrorMessage(WebElement errorCell, String dataField) {
        try {
            String title = errorCell.getAttribute("title");
            if (title != null && !title.isBlank()) {
                return title.trim();
            }

            List<WebElement> tooltips = errorCell.findElements(
                    By.cssSelector("[role='tooltip'], .employee-table__error-tooltip"));
            if (!tooltips.isEmpty()) {
                String tooltipText = tooltips.get(0).getText().trim();
                if (!tooltipText.isEmpty()) {
                    return tooltipText;
                }
            }

            List<WebElement> errorMessages = errorCell.findElements(
                    By.cssSelector(".error-message, [class*='error-message'], .validation-error"));
            if (!errorMessages.isEmpty()) {
                String msgText = errorMessages.get(0).getText().trim();
                if (!msgText.isEmpty()) {
                    return msgText;
                }
            }

            String ariaLabel = errorCell.getAttribute("aria-label");
            if (ariaLabel != null && ariaLabel.contains("error")) {
                return ariaLabel.trim();
            }

            String text = errorCell.getText();
            if (text != null && !text.isBlank()) {
                return text.trim();
            }

        } catch (Exception e) {
            log("Exception finding error message for field " + dataField + ": " + e.getMessage());
        }

        return null;
    }

    /**
     * Hover over a field/cell to trigger tooltip display.
     */
    public void hoverOverElement(WebElement element) {
        try {
            helper.scrollTo(element);
            helper.getJs().executeScript(
                    "var event = new MouseEvent('mouseover', { bubbles: true, cancelable: true, view: window }); arguments[0].dispatchEvent(event);",
                    element);
            Thread.sleep(400);
        } catch (Exception e) {
            log("Failed to hover over element: " + e.getMessage());
        }
    }

    /**
     * Hover over a field using its data-field attribute.
     */
    public void hoverOverField(String fieldName) {
        try {
            WebElement field = driver.findElement(By.cssSelector("td[data-field='" + fieldName + "']"));
            hoverOverElement(field);
            log("Hovered over field: " + fieldName);
        } catch (Exception e) {
            log("Failed to hover over field " + fieldName + ": " + e.getMessage());
        }
    }

    /**
     * Check if a specific field has an error indicator
     */
    public boolean fieldHasError(String fieldName) {
        try {
            List<WebElement> errorElements = driver.findElements(
                    By.cssSelector("td[data-field='" + fieldName + "'].employee-table__cell--error"));
            return !errorElements.isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * Get all fields that have errors
     */
    public List<String> getAllErrorFields() {
        List<String> errorFields = new java.util.ArrayList<>();
        try {
            List<WebElement> errorCells = driver.findElements(
                    By.cssSelector("#employee-table-wrapper td.employee-table__cell--error[data-field]"));
            for (WebElement cell : errorCells) {
                String dataField = cell.getAttribute("data-field");
                if (dataField != null && !dataField.isBlank()) {
                    errorFields.add(DataNormalizer.normalizeFieldName(dataField));
                }
            }
        } catch (Exception e) {
            log("Error getting all error fields: " + e.getMessage());
        }
        return errorFields;
    }

    private void log(String message) {
        System.out.println("[ERROR-COLLECTOR] " + message);
    }
}

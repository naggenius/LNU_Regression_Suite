package pages;

import java.util.ArrayList;
import java.util.List;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import steps.Hooks;
import util.DataNormalizer;

public class EmployeeTableHelper {

    public static void expandEmployeeRow(WebElement employeeRow) {
        try {
            List<WebElement> expandButtons = employeeRow.findElements(By.cssSelector("button.expand-btn"));
            if (expandButtons.isEmpty()) return;
            WebElement expandButton = expandButtons.get(0);
            if (!"true".equals(expandButton.getAttribute("aria-expanded"))) {
                ((org.openqa.selenium.JavascriptExecutor) Hooks.driver).executeScript("arguments[0].click();", expandButton);
                Thread.sleep(500);
            }
        } catch (Exception e) {
            System.out.println("  WARN — Failed to expand row: " + e.getMessage());
        }
    }

    public static void collapseEmployeeRow(WebElement employeeRow) {
        try {
            List<WebElement> expandButtons = employeeRow.findElements(By.cssSelector("button.expand-btn"));
            if (expandButtons.isEmpty()) return;
            WebElement expandButton = expandButtons.get(0);
            if ("true".equals(expandButton.getAttribute("aria-expanded"))) {
                ((org.openqa.selenium.JavascriptExecutor) Hooks.driver).executeScript("arguments[0].click();", expandButton);
            }
        } catch (Exception e) {
            // non-critical
        }
    }

    public static boolean isRowRed(WebElement employeeRow) {
        try {
            return !employeeRow.findElements(By.cssSelector(
                    "td.employee-table__cell--error[data-field]"
            )).isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public static List<String> getFailedFields(WebElement employeeRow) {
        List<String> fields = new ArrayList<>();
        try {
            List<WebElement> errorCells = employeeRow.findElements(By.cssSelector("td.employee-table__cell--error[data-field]"));
            for (WebElement cell : errorCells) {
                String field = cell.getAttribute("data-field");
                if (field != null && !field.isBlank()) {
                    fields.add(field.trim());
                }
            }
        } catch (Exception e) {
            System.out.println("  WARN — Failed to read failed fields: " + e.getMessage());
        }
        return fields;
    }

    public static WebElement findMatchingDependentRow(List<WebElement> depRows, String firstName, String lastName) {
        for (WebElement row : depRows) {
            List<WebElement> firstNameCells = row.findElements(By.cssSelector("td[data-field='firstName']"));
            List<WebElement> lastNameCells = row.findElements(By.cssSelector("td[data-field='lastName']"));
            String uiFirstName = firstNameCells.isEmpty() ? "" : DataNormalizer.safe(firstNameCells.get(0).getText()).toLowerCase();
            String uiLastName = lastNameCells.isEmpty() ? "" : DataNormalizer.safe(lastNameCells.get(0).getText()).toLowerCase();
            if (uiFirstName.equals(firstName) && uiLastName.equals(lastName)) {
                return row;
            }
        }
        return null;
    }

    public static WebElement findEmployeeRowBySsn(WebElement table, String normalizedSsn) {
        List<WebElement> rows = table.findElements(By.cssSelector("table tbody tr[data-row-id], table tbody tr"));
        for (WebElement row : rows) {
            try {
                WebElement ssnCell = row.findElement(By.cssSelector("td[data-field='ssn']"));
                String rowSsn = DataNormalizer.normalizeSsn(ssnCell.getText());
                if (normalizedSsn.equals(rowSsn)) {
                    return row;
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    public static void openEmployeeRowForEditing(WebElement employeeRow) {
        try {
            List<WebElement> editButtons = employeeRow.findElements(By.cssSelector(
                    "button[data-action='edit'], button[title*='edit'], button[aria-label*='edit'], button[class*='pencil'], a[class*='pencil'], a[title*='edit']"));
            if (!editButtons.isEmpty()) {
                editButtons.get(0).click();
                return;
            }

            List<WebElement> errorCells = employeeRow.findElements(By.cssSelector("td.employee-table__cell--error[data-field]"));
            if (!errorCells.isEmpty()) {
                errorCells.get(0).click();
                return;
            }

            List<WebElement> editableCells = employeeRow.findElements(By.cssSelector("td.editable-cell[data-field], td[data-field]"));
            if (!editableCells.isEmpty()) {
                editableCells.get(0).click();
                return;
            }
        } catch (Exception e) {
            System.out.println("  WARN — Failed to open row for editing: " + e.getMessage());
        }
    }
}

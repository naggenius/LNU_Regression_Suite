package steps;

import java.util.List;
import java.util.Map;
import java.util.ArrayList;
import java.util.LinkedHashMap;

import org.junit.Assert;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import pages.EmployeeTableHelper;
import util.BrowserHelper;
import util.ConfigReader;
import util.ErrorCollector;
import util.ExcelReader;
import util.ExcelUtils;
import util.ExecutionContext;
import util.ProductFieldMapper;
import util.TestContext;
import util.ValidationService;
import util.DataNormalizer;
import validation.ExpectedFailureValidator;
import validation.ProductValidationResult;
import validation.ValidationReportManager;
import validation.ValidationReportManager.ExpectedFailureRecord;

/**
 * Step definitions for validating uploaded enrollment data.
 * Compares UI-displayed values against source Excel file data.
 * Also handles expected failure validation (negative tests).
 */
public class DataValidationSteps {
    // ======================== UNIFIED FULL VALIDATION ========================

    @Then("all enrollment data in UI should match the Excel file for {string} scenario")
    public void all_enrollment_data_in_ui_should_match_the_excel_file(String scenarioType) {
        log("===== START FULL ENROLLMENT VALIDATION =====");

        ExecutionContext.setScenarioType(scenarioType);
        String customerNumber = ExecutionContext.getCustomerId();
        String fileName = ExecutionContext.getUploadFileName();
        ValidationReportManager.initReport(customerNumber);
        log("Scenario Type: " + scenarioType + " | Name: " + ExecutionContext.getScenarioName() + " | Reason: " + ExecutionContext.getScenarioReason());

        String excelPath = ExcelUtils.resolveValidationExcelPath(
            ConfigReader.get("upload.file.path"),
            ExecutionContext.getUploadFileName(),
            TestContext.getUploadedFileName());
        List<Map<String, String>> excelRows = ExcelReader.readEnrollmentData(excelPath);

        // Extract expected failures from Excel (if any)
        Map<String, String> expectedFailures = ExcelReader.extractExpectedFailures(excelRows);
        ExecutionContext.setExpectedFailuresPerEmployee(expectedFailures);
        if (!expectedFailures.isEmpty()) {
            log("Found " + expectedFailures.size() + " expected failure records");
        }

        // Build complete field map (employee core + all product fields)
        Map<String, String> allFields = ValidationService.buildFieldMap();

        // Get UI table and employee rows
        WebElement table = Hooks.driver.findElement(By.id("employee-table-wrapper"));

        // Delegate product-specific validation + reporting to ValidationService
        Map<String, Map<String, String>> excelBySsn = ValidationService.buildExcelSsnMap(excelRows, excelPath);
        ProductValidationResult enrollmentResult = ValidationService.validateEnrollmentProduct(table, excelRows, excelBySsn, allFields, customerNumber, fileName);

        // For negative scenarios, also build a customer-level expected-failure report
        // that loops through every employee SSN found in the Excel file.
        if ("negative".equalsIgnoreCase(scenarioType)) {
            List<ExpectedFailureRecord> expectedFailureRecords = buildCustomerExpectedFailureRecords(
                    excelPath,
                    selectedProductsForReport(),
                    errorCollectorForCurrentTable(),
                    customerNumber);
            ValidationReportManager.attachCustomerExpectedFailureResults(customerNumber, expectedFailureRecords);
        }

        // Final assertion
        long totalFailed = enrollmentResult.getMemberResults().stream()
                .filter(m -> !m.isAllPassed() || m.getDependents().stream().anyMatch(d -> !d.isAllPassed()))
                .count();
        long totalValidated = enrollmentResult.getMemberResults().size();
        long totalDeps = enrollmentResult.getMemberResults().stream()
                .mapToLong(m -> m.getDependents().size()).sum();

        log("===== SUMMARY: Customer=" + customerNumber + " | Employees=" + totalValidated
                + " | Dependents=" + totalDeps + " | Failed=" + totalFailed + " =====");

        if (totalValidated == 0) {
            throw new AssertionError("No UI employees validated against Excel — check SSN normalization");
        }

        Assert.assertEquals(
                "Enrollment validation failed for " + totalFailed + " employee(s). See Allure report.",
                0L, totalFailed);

        log("===== FULL ENROLLMENT VALIDATION COMPLETE =====");
    }

    // ====================== FAILURE TESTING ======================

    @When("user clicks on cell for employee with SSN {string} and field {string}")
    public void user_clicks_on_cell_for_employee_ssn_field(String ssn, String fieldName) {
        BrowserHelper helper = Hooks.browser();
        String normalizedSsn = DataNormalizer.normalizeSsn(ssn);

        log("Clicking field: " + fieldName + " for SSN: " + normalizedSsn);

        try {
            WebElement table = helper.waitForPresent(By.id("employee-table-wrapper"));
            WebElement row = EmployeeTableHelper.findEmployeeRowBySsn(table, normalizedSsn);
            if (row == null) {
                throw new RuntimeException("Employee not found with SSN: " + normalizedSsn);
            }

            WebElement targetCell = row.findElement(By.cssSelector("td[data-field='" + fieldName + "']"));
            helper.scrollTo(targetCell);
            Thread.sleep(300);
            targetCell.click();  // Trigger HTMX inline editing
            log("Clicked cell - SSN: " + normalizedSsn + ", Field: " + fieldName);
            Thread.sleep(500);

        } catch (Exception e) {
            log("ERROR clicking cell: " + e.getMessage());
            throw new RuntimeException(e);
        }
    }

    @Then("collect error messages from the form")
    public void collect_error_messages_from_the_form() {
        BrowserHelper helper = Hooks.browser();
        ErrorCollector errorCollector = new ErrorCollector(helper.getDriver(), helper);

        log("Collecting error messages from form...");

        try {
            Thread.sleep(500);
            Map<String, String> errorMessages = collectErrorsForCurrentFailureRow(errorCollector, helper);
            log("Error messages collected: " + errorMessages);
            ExecutionContext.setActualErrorsFromForm(errorMessages);

        } catch (Exception e) {
            log("Failed to collect error messages: " + e.getMessage());
            ExecutionContext.setActualErrorsFromForm(new java.util.HashMap<>());
        }
    }

    @Then("validate errors match expected failures for employee with SSN {string}")
    public void validate_errors_match_expected_failures(String ssn) {
        validateFailureForSsn(ssn);
    }

    @Then("validate errors match expected failures")
    public void validate_errors_match_expected_failures() {
        String ssn = ExecutionContext.getCurrentFailureSsn();
        if (ssn == null || ssn.isBlank()) {
            throw new AssertionError("No current failing employee SSN set in ExecutionContext");
        }
        validateFailureForSsn(ssn);
    }

    /**
     * Parse expected failures from comma-separated values.
     */
    private Map<String, String> parseExpectedFailures(String fields, String messages) {
        Map<String, String> result = new LinkedHashMap<>();

        if (fields == null || fields.isEmpty() || messages == null || messages.isEmpty()) {
            return result;
        }

        List<String> fieldList = List.of(fields.split(","));
        List<String> messageList = List.of(messages.split(","));

        for (int i = 0; i < fieldList.size(); i++) {
            String field = fieldList.get(i).trim();
            String message = i < messageList.size() ? messageList.get(i).trim() : "";
            if (!field.isEmpty()) {
                result.put(DataNormalizer.normalizeFieldName(field), message);
            }
        }

        return result;
    }

    private Map<String, String> collectErrorsForCurrentFailureRow(ErrorCollector errorCollector, BrowserHelper helper) {
        String ssn = ExecutionContext.getCurrentFailureSsn();
        if (ssn == null || ssn.isBlank()) {
            return errorCollector.collectErrorMessagesFromForm();
        }

        WebElement table = helper.getDriver().findElement(By.id("employee-table-wrapper"));
        WebElement row = EmployeeTableHelper.findEmployeeRowBySsn(table, DataNormalizer.normalizeSsn(ssn));
        if (row == null) {
            log("Could not locate row for current failure SSN: " + ssn + ", falling back to full form scan");
            return errorCollector.collectErrorMessagesFromForm();
        }

        // Open the row if required and hover over the error cells so the tooltips render.
        if (EmployeeTableHelper.isRowRed(row)) {
            List<String> failedFields = EmployeeTableHelper.getFailedFields(row);
            if (!failedFields.isEmpty()) {
                for (String field : failedFields) {
                    errorCollector.hoverOverField(field);
                }
            }
            return errorCollector.collectErrorMessagesFromRow(row);
        }

        // If the row is not red yet, try to open it in edit mode and then collect.
        EmployeeTableHelper.openEmployeeRowForEditing(row);
        try {
            Thread.sleep(400);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        return errorCollector.collectErrorMessagesFromRow(row);
    }

    private ExpectedFailureValidator.ValidationResult buildFailureValidationResult(String ssn) {
        String normalizedSsn = DataNormalizer.normalizeSsn(ssn);

        List<String> selectedProducts = ExecutionContext.getSelectedProducts();
        if (selectedProducts == null || selectedProducts.isEmpty()) {
            log("WARNING: No selected products found - will validate all fields");
            selectedProducts = new ArrayList<>();
        }
        log("Selected Products for validation: " + selectedProducts);

        String expectedFailureData = ExecutionContext.getExpectedFailure(normalizedSsn);
        Map<String, String> actualErrors = ExecutionContext.getActualErrorsFromForm();

        Map<String, String> actualErrorsFiltered = ProductFieldMapper.filterErrorsByProducts(
            actualErrors, selectedProducts);

        if (expectedFailureData == null || expectedFailureData.isEmpty()) {
            log("No expected failures found for SSN " + normalizedSsn + " - performing positive test");
            ExpectedFailureValidator.ValidationResult result =
                ExpectedFailureValidator.validatePositiveTest(actualErrorsFiltered);
            log("Positive Test Result: " + result.summary);
            return result;
        }

        String[] parts = expectedFailureData.split("\\|");
        String expectedFailureFields = parts.length > 0 ? parts[0] : "";
        String expectedErrorMessages = parts.length > 1 ? parts[1] : "";

        log("Expected Failures (all) - Fields: " + expectedFailureFields + " | Messages: " + expectedErrorMessages);

        Map<String, String> expectedFailuresMap = parseExpectedFailures(expectedFailureFields, expectedErrorMessages);
        Map<String, String> expectedFailuresFiltered = ProductFieldMapper.filterFailuresByProducts(
            expectedFailuresMap, selectedProducts);

        log("Expected Failures (filtered for " + selectedProducts + "): " + expectedFailuresFiltered);
        log("Actual Errors (filtered for " + selectedProducts + "): " + actualErrorsFiltered);

        ExpectedFailureValidator.ValidationResult result =
            ExpectedFailureValidator.validateFiltered(
                expectedFailuresFiltered,
                actualErrorsFiltered,
                selectedProducts);

        validation.ValidationReportManager.attachExpectedFailureResult(
                normalizedSsn,
                expectedFailuresFiltered,
                actualErrorsFiltered,
                result,
                selectedProducts);

        log("Negative Test Result: " + result.summary);
        log("Passed: " + result.passed);
        log("Missing Fields: " + result.missingFields);
        log("Unexpected Fields: " + result.unexpectedFields);
        log("Mismatched Messages: " + result.mismatchedMessages);

        return result;
    }

    private ExpectedFailureValidator.ValidationResult validateFailureForSsn(String ssn) {
        ExpectedFailureValidator.ValidationResult result = buildFailureValidationResult(ssn);
        Assert.assertTrue(result.summary, result.passed);
        return result;
    }

    private List<ExpectedFailureRecord> buildCustomerExpectedFailureRecords(String excelPath,
                                                                            List<String> selectedProducts,
                                                                            ErrorCollector errorCollector,
                                                                            String customerNumber) {
        List<ExpectedFailureRecord> records = new ArrayList<>();
        BrowserHelper helper = Hooks.browser();
        List<String> employeeSsns = ExcelReader.extractEmployeeSSNs(excelPath);

        log("Building customer-level negative report for customer " + customerNumber + " with " + employeeSsns.size() + " employee SSN(s)");

        try {
            for (String ssn : employeeSsns) {
                String normalizedSsn = DataNormalizer.normalizeSsn(ssn);
                ExecutionContext.setCurrentFailureSsn(normalizedSsn);

                Map<String, String> actualErrors = collectErrorsForCurrentFailureRow(errorCollector, helper);
                Map<String, String> actualErrorsFiltered = ProductFieldMapper.filterErrorsByProducts(actualErrors, selectedProducts);

                String expectedFailureData = ExecutionContext.getExpectedFailure(normalizedSsn);
                ExpectedFailureValidator.ValidationResult result;
                Map<String, String> expectedFailuresFiltered;

                if (expectedFailureData == null || expectedFailureData.isBlank()) {
                    expectedFailuresFiltered = new LinkedHashMap<>();
                    result = ExpectedFailureValidator.validatePositiveTest(actualErrorsFiltered);
                } else {
                    String[] parts = expectedFailureData.split("\\|");
                    String expectedFailureFields = parts.length > 0 ? parts[0] : "";
                    String expectedErrorMessages = parts.length > 1 ? parts[1] : "";

                    Map<String, String> expectedFailuresMap = parseExpectedFailures(expectedFailureFields, expectedErrorMessages);
                    expectedFailuresFiltered = ProductFieldMapper.filterFailuresByProducts(expectedFailuresMap, selectedProducts);
                    result = ExpectedFailureValidator.validateFiltered(expectedFailuresFiltered, actualErrorsFiltered, selectedProducts);
                }

                records.add(new ExpectedFailureRecord(
                        normalizedSsn,
                        expectedFailuresFiltered,
                        actualErrorsFiltered,
                        result,
                        new ArrayList<>(selectedProducts)
                ));
            }
        } finally {
            ExecutionContext.clearCurrentFailureSsn();
        }

        return records;
    }

    private List<String> selectedProductsForReport() {
        List<String> selectedProducts = ExecutionContext.getSelectedProducts();
        return selectedProducts == null ? new ArrayList<>() : new ArrayList<>(selectedProducts);
    }

    private ErrorCollector errorCollectorForCurrentTable() {
        BrowserHelper helper = Hooks.browser();
        return new ErrorCollector(helper.getDriver(), helper);
    }

    // ======================== READ SSN FROM EXCEL (SIMPLE) ========================

    @When("scenario metadata is {string} and {string}")
    public void scenario_metadata_is_name_and_reason(String name, String reason) {
        ExecutionContext.setScenarioName(name);
        ExecutionContext.setScenarioReason(reason);
        log("Scenario metadata set: name='" + name + "' reason='" + reason + "'");
    }


    private void log(String msg) {
        System.out.println("[VALIDATION] " + msg);
    }
}

package util;

import java.util.*;

import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

import pages.EmployeeTableHelper;
import validation.FieldResult;
import validation.MemberResult;
import validation.ProductValidationResult;
import validation.ValidationReportManager;
import validation.CustomerValidationResult;

public class ValidationService {

    public static Map<String, Map<String, String>> buildExcelSsnMap(List<Map<String, String>> rows, String path) {
        Map<String, Map<String, String>> ssnMap = new LinkedHashMap<>();

        for (Map<String, String> row : rows) {
            if (!"Employee".equalsIgnoreCase(ExcelReader.getValue(row, "Transaction"))) continue;

            String ssn = DataNormalizer.normalizeSsn(ExcelReader.getValue(row, "Employee SSN", "SSN", "Member SSN", "Emp SSN"));
            if (ssn.isEmpty()) {
                System.out.println("SKIP — Employee row with empty SSN");
                continue;
            }
            if (ssnMap.containsKey(ssn)) {
                System.out.println("WARN — Duplicate SSN: " + ssn);
            }
            ssnMap.put(ssn, row);
        }

        if (ssnMap.isEmpty()) {
            throw new AssertionError("No Employee rows found in: " + path);
        }
        return ssnMap;
    }

    public static Map<String, String> buildFieldMap() {
        Map<String, String> fieldMap = new LinkedHashMap<>();

        // Core employee/dependent fields
        fieldMap.put("Employee SSN", "ssn");
        fieldMap.put("Last Name", "lastName");
        fieldMap.put("First Name", "firstName");
        fieldMap.put("Middle Initial", "middleInitial");
        fieldMap.put("DOB", "dob");
        fieldMap.put("Gender", "gender");
        fieldMap.put("Relationship Code", "relationshipCode");
        fieldMap.put("Hire Date", "hireDate");
        fieldMap.put("Address 1", "address1");
        fieldMap.put("Address 2", "address2");
        fieldMap.put("City", "city");
        fieldMap.put("State", "state");
        fieldMap.put("Zip Code", "zipCode");
        fieldMap.put("Department Code", "departmentCode");
        fieldMap.put("Salary", "salary");
        fieldMap.put("Salary Type", "salaryType");

        // Dental
        fieldMap.put("Division Dental", "divisionDental");
        fieldMap.put("Class Dental", "classDental");
        fieldMap.put("Dental Tier", "dentalTier");
        fieldMap.put("Dental PPO", "dentalPpo");

        // Vision
        fieldMap.put("Division Vision", "divisionVision");
        fieldMap.put("Class Vision", "classVision");
        fieldMap.put("Vision Coverage Tier", "visionCoverageTier");
        fieldMap.put("Vision Plan", "visionPlan");

        // COBRA
        fieldMap.put("COBRA Start Date", "cobraStartDate");
        fieldMap.put("COBRA End Date", "cobraEndDate");

        // Basic Life
        fieldMap.put("Division Basic Life", "divisionBasicLife");
        fieldMap.put("Class Basic Life", "classBasicLife");
        fieldMap.put("Basic Life", "basicLife");
        fieldMap.put("Basic Dependent Life", "basicDependentLife");

        // Optional Life / AD&D
        fieldMap.put("Division Optional Life/AD&D", "divisionOptionalLifeAdAndD");
        fieldMap.put("Class Optional Life/AD&D", "classOptionalLifeAdAndD");
        fieldMap.put("Employee Optional Life", "employeeOptionalLife");
        fieldMap.put("Spouse Optional Life", "spouseOptionalLife");
        fieldMap.put("Child Optional Life", "childOptionalLife");

        // Accident
        fieldMap.put("Division Accident", "divisionAccident");
        fieldMap.put("Group Accident Subcode", "groupAccidentSubcode");
        fieldMap.put("Group Accident Branch", "groupAccidentBranch");
        fieldMap.put("Group Accident Tier", "groupAccidentTier");
        fieldMap.put("Accident Option", "accidentOption");

        return fieldMap;
    }

    public static void validateFieldsCollecting(WebElement row, Map<String, String> excelRow,
                                          Map<String, String> fieldMap, MemberResult member) {
        for (Map.Entry<String, String> entry : fieldMap.entrySet()) {
            String excelColumn = entry.getKey();
            String dataField = entry.getValue();

            List<WebElement> cells = row.findElements(By.cssSelector("td[data-field='" + dataField + "']"));
            if (cells.isEmpty()) {
                member.addFieldResult(FieldResult.skipped(excelColumn, "Field not in UI"));
                continue;
            }

            String excelRaw = DataNormalizer.safe(ExcelReader.getValue(excelRow, excelColumn));
            if (DataNormalizer.isIgnorable(excelRaw)) {
                member.addFieldResult(FieldResult.skipped(excelColumn, "Excel value empty"));
                continue;
            }

            String uiRaw = DataNormalizer.safe(cells.get(0).getText());
            DataNormalizer.FieldType type = DataNormalizer.resolveFieldType(excelColumn);
            DataNormalizer.ComparisonResult comparison = DataNormalizer.compare(type, excelRaw, uiRaw);

            if (comparison.matched) {
                member.addFieldResult(FieldResult.pass(excelColumn, comparison.excel, comparison.ui));
                System.out.println("  MATCH | " + excelColumn + " | Excel=" + comparison.excel + " | UI=" + comparison.ui);
            } else {
                member.addFieldResult(FieldResult.fail(excelColumn, comparison.excel, comparison.ui));
                System.out.println("  FAIL  | " + excelColumn + " | Excel=" + comparison.excel + " | UI=" + comparison.ui);
            }
        }
    }

    private static void validateNegativeRowCollecting(WebElement row,
                                                      Map<String, String> excelRow,
                                                      Map<String, String> fieldMap,
                                                      MemberResult member,
                                                      Map<String, String> expectedFailureMap,
                                                      Map<String, String> actualErrors) {
        Set<String> expectedFailureFields = new LinkedHashSet<>(expectedFailureMap.keySet());

        for (Map.Entry<String, String> entry : fieldMap.entrySet()) {
            String excelColumn = entry.getKey();
            String dataField = entry.getValue();
            String normalizedExcelColumn = DataNormalizer.normalizeFieldName(excelColumn);

            List<WebElement> cells = row.findElements(By.cssSelector("td[data-field='" + dataField + "']"));
            String excelRaw = DataNormalizer.safe(ExcelReader.getValue(excelRow, excelColumn));

            if (expectedFailureFields.contains(normalizedExcelColumn)) {
                String expectedError = expectedFailureMap.get(normalizedExcelColumn);
                String actualError = actualErrors.getOrDefault(DataNormalizer.normalizeFieldName(dataField), "");
                if (!actualError.isBlank() && normalizeMessage(expectedError).equals(normalizeMessage(actualError))) {
                    member.addFieldResult(FieldResult.pass(excelColumn, expectedError, actualError));
                    System.out.println("  MATCH | FAIL FIELD " + excelColumn + " | Expected Error=" + expectedError + " | UI=" + actualError);
                } else {
                    member.addFieldResult(FieldResult.fail(excelColumn, expectedError, actualError));
                    System.out.println("  FAIL  | FAIL FIELD " + excelColumn + " | Expected Error=" + expectedError + " | UI=" + actualError);
                }
                continue;
            }

            if (cells.isEmpty()) {
                member.addFieldResult(FieldResult.skipped(excelColumn, "Field not in UI"));
                continue;
            }

            if (DataNormalizer.isIgnorable(excelRaw)) {
                member.addFieldResult(FieldResult.skipped(excelColumn, "Excel value empty"));
                continue;
            }

            String uiRaw = DataNormalizer.safe(cells.get(0).getText());
            DataNormalizer.FieldType type = DataNormalizer.resolveFieldType(excelColumn);
            DataNormalizer.ComparisonResult comparison = DataNormalizer.compare(type, excelRaw, uiRaw);

            if (comparison.matched) {
                member.addFieldResult(FieldResult.pass(excelColumn, comparison.excel, comparison.ui));
                System.out.println("  MATCH | " + excelColumn + " | Excel=" + comparison.excel + " | UI=" + comparison.ui);
            } else {
                member.addFieldResult(FieldResult.fail(excelColumn, comparison.excel, comparison.ui));
                System.out.println("  FAIL  | " + excelColumn + " | Excel=" + comparison.excel + " | UI=" + comparison.ui);
            }
        }

        for (Map.Entry<String, String> actual : actualErrors.entrySet()) {
            if (!expectedFailureFields.contains(actual.getKey())) {
                member.addFieldResult(FieldResult.fail("Unexpected UI Error: " + actual.getKey(), "", actual.getValue()));
                System.out.println("  FAIL  | Unexpected UI Error: " + actual.getKey() + " | UI=" + actual.getValue());
            }
        }

        if (expectedFailureFields.isEmpty() && !actualErrors.isEmpty()) {
            member.addFieldResult(FieldResult.fail("Unexpected Red Row", "Expected no UI errors", "Row has UI errors: " + actualErrors.keySet()));
        }
    }

    private static Map<String, String> extractExpectedFailureMap(Map<String, String> excelRow) {
        Map<String, String> result = new LinkedHashMap<>();

        String fields = ExcelReader.getValue(excelRow, "FAILED FIELD", "failed_field", "Failed Field", "failed field");
        String messages = ExcelReader.getValue(excelRow, "Expected Error Message", "expected_error_message", "Expected Error Messages", "expected_error_messages");

        if (fields == null || fields.isBlank()) {
            return result;
        }

        List<String> fieldList = Arrays.asList(fields.split(","));
        List<String> messageList = messages == null || messages.isBlank() ? Collections.emptyList() : Arrays.asList(messages.split(","));

        for (int i = 0; i < fieldList.size(); i++) {
            String field = DataNormalizer.normalizeFieldName(fieldList.get(i));
            if (field.isEmpty()) {
                continue;
            }
            String message = i < messageList.size() ? messageList.get(i).trim() : "";
            result.put(field, message);
        }

        return result;
    }

    private static Map<String, String> collectRowErrorMessages(WebElement row) {
        Map<String, String> errors = new LinkedHashMap<>();
        try {
            List<WebElement> errorCells = row.findElements(By.cssSelector("td.employee-table__cell--error[data-field]"));
            for (WebElement errorCell : errorCells) {
                String dataField = errorCell.getAttribute("data-field");
                if (dataField == null || dataField.isBlank()) {
                    continue;
                }
                String normalizedField = DataNormalizer.normalizeFieldName(dataField);
                String message = findErrorMessage(errorCell);
                if (message != null && !message.isBlank()) {
                    errors.put(normalizedField, message.trim());
                }
            }
        } catch (Exception e) {
            System.out.println("  WARN — Failed to collect row error messages: " + e.getMessage());
        }
        return errors;
    }

    private static String findErrorMessage(WebElement errorCell) {
        try {
            String title = errorCell.getAttribute("title");
            if (title != null && !title.isBlank()) {
                return title.trim();
            }

            List<WebElement> tooltips = errorCell.findElements(By.cssSelector("[role='tooltip'], .employee-table__error-tooltip"));
            if (!tooltips.isEmpty()) {
                String tooltipText = tooltips.get(0).getText().trim();
                if (!tooltipText.isEmpty()) {
                    return tooltipText;
                }
            }

            List<WebElement> errorMessages = errorCell.findElements(By.cssSelector(".error-message, [class*='error-message'], .validation-error"));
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
        } catch (Exception ignored) {
        }
        return null;
    }

    private static String normalizeMessage(String message) {
        if (message == null) {
            return "";
        }
        return message.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    public static Map<String, List<Map<String, String>>> buildDependentMap(List<Map<String, String>> excelRows) {
        Map<String, List<Map<String, String>>> dependentMap = new LinkedHashMap<>();

        for (Map<String, String> row : excelRows) {
            String txn = ExcelReader.getValue(row, "Transaction");
            if (!"Dependent".equalsIgnoreCase(txn)) continue;

            String empSsn = DataNormalizer.normalizeSsn(ExcelReader.getValue(row, "Employee SSN", "SSN", "Member SSN", "Emp SSN"));
            if (empSsn.isEmpty()) continue;

            dependentMap.computeIfAbsent(empSsn, k -> new ArrayList<>()).add(row);
        }

        return dependentMap;
    }

    /**
     * Validate Enrollment product (employees + dependents) and attach Allure report.
     * Returns the ProductValidationResult for further assertions by the caller.
     */
    public static ProductValidationResult validateEnrollmentProduct(WebElement table, List<Map<String, String>> excelRows, Map<String, Map<String, String>> excelBySsn, Map<String, String> allFields, String customerNumber, String fileName) {

        Map<String, List<Map<String, String>>> excelDependents = buildDependentMap(excelRows);
        Map<String, String> depFieldMap = buildDependentFields();
        String scenarioType = DataNormalizer.safe(ExecutionContext.getScenarioType());
        boolean negativeScenario = "negative".equalsIgnoreCase(scenarioType);

        CustomerValidationResult customerResult = new CustomerValidationResult(customerNumber, fileName);
        ProductValidationResult enrollmentResult = new ProductValidationResult("Enrollment");

        List<WebElement> employeeRows = table.findElements(By.cssSelector("tr.employee-table__row"));

        for (WebElement row : employeeRows) {
            String uiSsn = DataNormalizer.normalizeSsn(
                    DataNormalizer.safe(row.findElement(By.cssSelector("td[data-field='ssn']")).getText()));

            if (!excelBySsn.containsKey(uiSsn)) {
                System.out.println("SKIP — UI SSN not in Excel: " + uiSsn);
                continue;
            }

            Map<String, String> excelRow = excelBySsn.get(uiSsn);
            String empName = DataNormalizer.safe(ExcelReader.getValue(excelRow, "First Name")) + " " + DataNormalizer.safe(ExcelReader.getValue(excelRow, "Last Name"));

            boolean uiRowRed = EmployeeTableHelper.isRowRed(row);
            MemberResult.ValidationScenario scenario = (negativeScenario || uiRowRed)
                    ? MemberResult.ValidationScenario.NEGATIVE
                    : MemberResult.ValidationScenario.POSITIVE;
            MemberResult empResult = MemberResult.employee(uiSsn, empName.trim(), scenario);
            System.out.println("--- Validating Employee SSN: " + uiSsn + " ---");

            if (negativeScenario) {
                validateNegativeEmployeeRow(row, excelRow, allFields, empResult);
            } else {
                validatePositiveEmployeeRow(row, excelRow, allFields, empResult, uiRowRed, uiSsn);
            }

            // Validate dependents if present
            List<Map<String, String>> expectedDeps = excelDependents.getOrDefault(uiSsn, new ArrayList<>());
            if (!expectedDeps.isEmpty()) {
                EmployeeTableHelper.expandEmployeeRow(row);

                String rowId = row.getAttribute("data-row-id");
                List<WebElement> depRows = table.findElements(
                        By.cssSelector("tr[data-row-id='" + rowId + "-dependents'] tr.dependent-row"));

                System.out.println("  Dependents: " + expectedDeps.size() + " expected, " + depRows.size() + " found in UI");

                for (Map<String, String> excelDep : expectedDeps) {
                    String depFirstName = DataNormalizer.safe(ExcelReader.getValue(excelDep, "First Name")).toLowerCase();
                    String depLastName = DataNormalizer.safe(ExcelReader.getValue(excelDep, "Last Name")).toLowerCase();
                    String depName = DataNormalizer.safe(ExcelReader.getValue(excelDep, "First Name")) + " " + DataNormalizer.safe(ExcelReader.getValue(excelDep, "Last Name"));
                    String depSsn = DataNormalizer.normalizeSsn(DataNormalizer.safe(ExcelReader.getValue(excelDep, "Dependent SSN", "Employee SSN", "SSN")));

                    MemberResult depResult = MemberResult.dependent(
                            depSsn.isEmpty() ? depName : depSsn, depName.trim(), uiSsn);

                    WebElement matchedRow = EmployeeTableHelper.findMatchingDependentRow(depRows, depFirstName, depLastName);
                    if (matchedRow == null) {
                        depResult.addFieldResult(FieldResult.fail("Match", "Expected in UI", "Not found"));
                    } else {
                        validateFieldsCollecting(matchedRow, excelDep, depFieldMap, depResult);
                    }
                    empResult.addDependent(depResult);
                }
                EmployeeTableHelper.collapseEmployeeRow(row);
            }

            enrollmentResult.addMemberResult(empResult);

            if (empResult.isAllPassed() && empResult.getDependents().stream().allMatch(MemberResult::isAllPassed)) {
                System.out.println("  RESULT: ALL FIELDS MATCH for " + uiSsn);
            } else {
                System.out.println("  RESULT: FAILURES detected for " + uiSsn);
            }
        }

        customerResult.addProductResult(enrollmentResult);
        ValidationReportManager.attachCustomerResults(customerResult);

        return enrollmentResult;
    }

    private static void validatePositiveEmployeeRow(WebElement row,
                                                    Map<String, String> excelRow,
                                                    Map<String, String> allFields,
                                                    MemberResult empResult,
                                                    boolean uiRowRed,
                                                    String uiSsn) {
        validateFieldsCollecting(row, excelRow, allFields, empResult);

        if (uiRowRed) {
            System.out.println("  WARN — Red row detected for " + uiSsn + " (unexpected in positive scenario)");
            empResult.addFieldResult(FieldResult.fail("Row State", "Expected normal row", "Row marked red"));
        }
    }

    private static void validateNegativeEmployeeRow(WebElement row,
                                                    Map<String, String> excelRow,
                                                    Map<String, String> allFields,
                                                    MemberResult empResult) {
        Map<String, String> expectedFailureMap = extractExpectedFailureMap(excelRow);
        Map<String, String> rowErrors = collectRowErrorMessages(row);
        validateNegativeRowCollecting(row, excelRow, allFields, empResult, expectedFailureMap, rowErrors);
    }

    private static Map<String, String> buildDependentFields() {
        Map<String, String> depFieldMap = new LinkedHashMap<>();
        depFieldMap.put("First Name", "firstName");
        depFieldMap.put("Last Name", "lastName");
        depFieldMap.put("Middle Name", "middleName");
        depFieldMap.put("Relationship", "relationshipCode");
        depFieldMap.put("Date of Birth", "dateOfBirth");
        depFieldMap.put("Gender", "gender");
        depFieldMap.put("DHMO Facility Code", "dhmoFacilityCode");
        return depFieldMap;
    }

    // helper methods moved to pages.EmployeeTableHelper
}

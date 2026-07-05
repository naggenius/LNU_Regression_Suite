package util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ExecutionContext {

    private static String customerId;
    private static String uploadFileName;
    private static String uploadFilePath;
    private static List<String> selectedProducts = new ArrayList<>();
    private static Map<String, String> expectedFailuresPerEmployee = new HashMap<>();  // SSN -> failed_field|expected_error_message
    private static Map<String, String> actualErrorsFromForm = new HashMap<>();  // fieldName -> errorMessage
    private static String currentFailureSsn;
    private static String scenarioType;
    private static String scenarioName;
    private static String scenarioReason;

    public static String getCustomerId() {
        return customerId;
    }

    public static void setCustomerId(String customerId) {
        ExecutionContext.customerId = customerId;
    }

    public static String getUploadFileName() {
        return uploadFileName;
    }

    public static void setUploadFileName(String uploadFileName) {
        ExecutionContext.uploadFileName = uploadFileName;
    }

    public static String getUploadFilePath() {
        return uploadFilePath;
    }

    public static void setUploadFilePath(String uploadFilePath) {
        ExecutionContext.uploadFilePath = uploadFilePath;
    }

    public static List<String> getSelectedProducts() {
        return selectedProducts;
    }

    public static void setSelectedProducts(List<String> products) {
        ExecutionContext.selectedProducts = new ArrayList<>(products);
    }

    public static void addSelectedProduct(String product) {
        if (!ExecutionContext.selectedProducts.contains(product)) {
            ExecutionContext.selectedProducts.add(product);
        }
    }

    public static void clearSelectedProducts() {
        ExecutionContext.selectedProducts.clear();
    }

    public static Map<String, String> getExpectedFailuresPerEmployee() {
        return expectedFailuresPerEmployee;
    }

    public static void setExpectedFailuresPerEmployee(Map<String, String> failures) {
        ExecutionContext.expectedFailuresPerEmployee = new HashMap<>(failures);
    }

    public static void addExpectedFailure(String ssn, String failedField, String expectedErrorMessage) {
        String key = ssn;
        String value = failedField + "|" + expectedErrorMessage;
        ExecutionContext.expectedFailuresPerEmployee.put(key, value);
    }

    public static String getExpectedFailure(String ssn) {
        return ExecutionContext.expectedFailuresPerEmployee.get(ssn);
    }

    public static void clearExpectedFailures() {
        ExecutionContext.expectedFailuresPerEmployee.clear();
    }

    public static Map<String, String> getActualErrorsFromForm() {
        return actualErrorsFromForm;
    }

    public static void setActualErrorsFromForm(Map<String, String> errors) {
        ExecutionContext.actualErrorsFromForm = new HashMap<>(errors);
    }

    public static void clearActualErrorsFromForm() {
        ExecutionContext.actualErrorsFromForm.clear();
    }

    public static String getCurrentFailureSsn() {
        return currentFailureSsn;
    }

    public static void setCurrentFailureSsn(String currentFailureSsn) {
        ExecutionContext.currentFailureSsn = currentFailureSsn;
    }

    public static void clearCurrentFailureSsn() {
        currentFailureSsn = null;
    }

    public static String getScenarioType() {
        return scenarioType;
    }

    public static void setScenarioType(String scenarioType) {
        ExecutionContext.scenarioType = scenarioType;
    }

    public static String getScenarioName() {
        return scenarioName;
    }

    public static void setScenarioName(String scenarioName) {
        ExecutionContext.scenarioName = scenarioName;
    }

    public static String getScenarioReason() {
        return scenarioReason;
    }

    public static void setScenarioReason(String scenarioReason) {
        ExecutionContext.scenarioReason = scenarioReason;
    }

    public static void clearScenarioMetadata() {
        scenarioType = null;
        scenarioName = null;
        scenarioReason = null;
    }

    public static void clear() {
        customerId = null;
        uploadFileName = null;
        uploadFilePath = null;
        currentFailureSsn = null;
        scenarioType = null;
        scenarioName = null;
        scenarioReason = null;
        selectedProducts.clear();
        expectedFailuresPerEmployee.clear();
        actualErrorsFromForm.clear();
    }
}

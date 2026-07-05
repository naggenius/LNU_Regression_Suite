package validation;

import util.DataNormalizer;

import java.util.*;

/**
 * Validates expected failures against actual errors found on the form.
 * Compares field names and error messages.
 */
public class ExpectedFailureValidator {

    /**
     * Result of validating expected vs actual errors
     */
    public static class ValidationResult {
        public boolean passed;
        public List<String> expectedFields;
        public List<String> expectedMessages;
        public Map<String, String> actualErrors;
        public List<String> missingFields;
        public List<String> unexpectedFields;
        public List<String> mismatchedMessages;
        public String summary;

        @Override
        public String toString() {
            return "ValidationResult{" +
                    "passed=" + passed +
                    ", expected=" + expectedFields +
                    ", actual=" + actualErrors.keySet() +
                    ", missing=" + missingFields +
                    ", unexpected=" + unexpectedFields +
                    ", mismatchedMessages=" + mismatchedMessages +
                    ", summary='" + summary + '\'' +
                    '}';
        }
    }

    /**
     * Validate expected failures against actual errors
     *
     * @param expectedFailureFields Comma-separated field names (e.g., "zipCode,salary")
     * @param expectedErrorMessages Comma-separated error messages (e.g., "Zip Code required,Salary required")
     * @param actualErrorsFromUI Map of field -> error message from form
     * @return ValidationResult
     */
    public static ValidationResult validate(
            String expectedFailureFields,
            String expectedErrorMessages,
            Map<String, String> actualErrorsFromUI) {

        ValidationResult result = new ValidationResult();
        result.expectedFields = parseCommaSeparatedValues(expectedFailureFields);
        result.expectedMessages = parseCommaSeparatedValues(expectedErrorMessages);
        result.actualErrors = normalizeErrorMap(actualErrorsFromUI);
        result.missingFields = new ArrayList<>();
        result.unexpectedFields = new ArrayList<>();
        result.mismatchedMessages = new ArrayList<>();

        log("=== EXPECTED FAILURE VALIDATION ===");
        log("Expected Fields: " + result.expectedFields);
        log("Expected Messages: " + result.expectedMessages);
        log("Actual Errors: " + result.actualErrors);

        compareExpectedAndActual(result, buildExpectedMap(result.expectedFields, result.expectedMessages));
        result.passed = result.missingFields.isEmpty() && result.mismatchedMessages.isEmpty() && result.unexpectedFields.isEmpty();
        result.summary = generateSummary(result);

        log("Result: " + (result.passed ? "PASS" : "FAIL"));
        log("Summary: " + result.summary);
        log("=====================================");

        return result;
    }

    /**
     * Validate expected failures against actual errors
     * Already filtered for product relevance
     *
     * @param expectedFailures Pre-filtered map of field -> error message
     * @param actualErrors Pre-filtered map of field -> error message
     * @param selectedProducts List of selected products (for logging)
     * @return ValidationResult
     */
    public static ValidationResult validateFiltered(
            Map<String, String> expectedFailures,
            Map<String, String> actualErrors,
            List<String> selectedProducts) {
        
        ValidationResult result = new ValidationResult();
        result.expectedFields = new ArrayList<>();
        result.expectedMessages = new ArrayList<>();
        result.actualErrors = normalizeErrorMap(actualErrors);
        result.missingFields = new ArrayList<>();
        result.unexpectedFields = new ArrayList<>();
        result.mismatchedMessages = new ArrayList<>();

        Map<String, String> normalizedExpected = normalizeErrorMap(expectedFailures);
        for (Map.Entry<String, String> entry : normalizedExpected.entrySet()) {
            result.expectedFields.add(entry.getKey());
            result.expectedMessages.add(entry.getValue());
        }

        log("=== FILTERED EXPECTED FAILURE VALIDATION ===");
        log("Selected Products: " + selectedProducts);
        log("Expected Fields (filtered): " + result.expectedFields);
        log("Expected Messages (filtered): " + result.expectedMessages);
        log("Actual Errors (filtered): " + result.actualErrors);

        compareExpectedAndActual(result, normalizedExpected);
        result.passed = result.missingFields.isEmpty() && result.mismatchedMessages.isEmpty() && result.unexpectedFields.isEmpty();
        result.summary = generateSummary(result);

        log("Result: " + (result.passed ? "PASS" : "FAIL"));
        log("Summary: " + result.summary);
        log("=====================================");

        return result;
    }

    /**
     * Validate for positive test (no failures expected)
     */
    public static ValidationResult validatePositiveTest(Map<String, String> actualErrorsFromUI) {
        ValidationResult result = new ValidationResult();
        result.expectedFields = new ArrayList<>();
        result.expectedMessages = new ArrayList<>();
        result.actualErrors = normalizeErrorMap(actualErrorsFromUI);
        result.missingFields = new ArrayList<>();
        result.unexpectedFields = new ArrayList<>(result.actualErrors.keySet());
        result.mismatchedMessages = new ArrayList<>();

        result.passed = result.actualErrors.isEmpty();
        result.summary = result.passed ? "PASS - No errors found as expected" : 
                        "FAIL - Unexpected errors found: " + String.join(", ", result.unexpectedFields);

        log("=== POSITIVE TEST VALIDATION ===");
        log("Expected: No errors");
        log("Actual Errors: " + result.actualErrors);
        log("Result: " + (result.passed ? "PASS" : "FAIL"));
        log("==================================");

        return result;
    }

    private static void compareExpectedAndActual(ValidationResult result, Map<String, String> expectedErrors) {
        for (Map.Entry<String, String> expected : expectedErrors.entrySet()) {
            String expectedField = expected.getKey();
            String expectedMessage = normalizeMessage(expected.getValue());

            if (!result.actualErrors.containsKey(expectedField)) {
                result.missingFields.add(expectedField);
                log("MISSING: " + expectedField);
                continue;
            }

            String actualMessage = normalizeMessage(result.actualErrors.get(expectedField));
            if (!expectedMessage.isEmpty() && !actualMessage.isEmpty() && !expectedMessage.equals(actualMessage)) {
                result.mismatchedMessages.add(expectedField + " -> expected: " + expected.getValue() + " | actual: " + result.actualErrors.get(expectedField));
                log("MISMATCH: " + expectedField + " expected='" + expected.getValue() + "' actual='" + result.actualErrors.get(expectedField) + "'");
            }
        }

        for (String actualField : result.actualErrors.keySet()) {
            if (!expectedErrors.containsKey(actualField)) {
                result.unexpectedFields.add(actualField);
                log("UNEXPECTED: " + actualField);
            }
        }
    }

    private static Map<String, String> buildExpectedMap(List<String> fields, List<String> messages) {
        Map<String, String> result = new LinkedHashMap<>();
        for (int i = 0; i < fields.size(); i++) {
            String field = normalizeFieldKey(fields.get(i));
            String message = i < messages.size() ? messages.get(i) : "";
            if (!field.isEmpty()) {
                result.put(field, message);
            }
        }
        return result;
    }

    private static List<String> parseCommaSeparatedValues(String value) {
        List<String> result = new ArrayList<>();
        if (value == null || value.trim().isEmpty()) {
            return result;
        }

        String[] parts = value.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private static Map<String, String> normalizeErrorMap(Map<String, String> input) {
        Map<String, String> normalized = new LinkedHashMap<>();
        if (input == null) {
            return normalized;
        }
        for (Map.Entry<String, String> entry : input.entrySet()) {
            String key = normalizeFieldKey(entry.getKey());
            if (key.isEmpty()) {
                continue;
            }
            normalized.put(key, entry.getValue() == null ? "" : entry.getValue().trim());
        }
        return normalized;
    }

    private static String normalizeFieldKey(String field) {
        return DataNormalizer.normalizeFieldName(field);
    }

    private static String normalizeMessage(String message) {
        if (message == null) {
            return "";
        }
        return message.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    private static String generateSummary(ValidationResult result) {
        if (result.passed) {
            return "PASS - All expected errors found, no unexpected errors";
        }

        List<String> failures = new ArrayList<>();

        if (!result.missingFields.isEmpty()) {
            failures.add("Missing errors for: " + String.join(", ", result.missingFields));
        }

        if (!result.mismatchedMessages.isEmpty()) {
            failures.add("Mismatched messages for: " + String.join(", ", result.mismatchedMessages));
        }

        if (!result.unexpectedFields.isEmpty()) {
            failures.add("Unexpected errors found: " + String.join(", ", result.unexpectedFields));
        }

        return "FAIL - " + String.join(" | ", failures);
    }

    private static void log(String message) {
        System.out.println("[EXPECTED-FAILURE-VALIDATOR] " + message);
    }
}

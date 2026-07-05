package util;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;

import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class ExcelReader {

    /**
     * Read enrollment data from Excel file.
     * Supports new columns at the end:
     *   - failed_field: comma-separated field names that should fail
     *   - expected_error_message: comma-separated expected error messages
     */
    public static List<Map<String, String>> readEnrollmentData(String filePath) {

        List<Map<String, String>> rows = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();

        try (FileInputStream fis = new FileInputStream(filePath);
             Workbook workbook = WorkbookFactory.create(fis)) {

            Sheet sheet = workbook.getSheetAt(1);
            Row headerRow = sheet.getRow(0);

            List<String> headers = new ArrayList<>();
            for (Cell cell : headerRow) {
                headers.add(formatter.formatCellValue(cell).trim());
            }

            int txnIndex = headers.indexOf("Transaction");

            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }

                Cell txnCell = row.getCell(txnIndex, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
                String txn = formatter.formatCellValue(txnCell).trim();

                if (!txn.equalsIgnoreCase("Employee") && !txn.equalsIgnoreCase("Dependent")) {
                    continue;
                }

                Map<String, String> data = new HashMap<>();
                for (int j = 0; j < headers.size(); j++) {
                    Cell cell = row.getCell(j, Row.MissingCellPolicy.CREATE_NULL_AS_BLANK);
                    data.put(headers.get(j), formatter.formatCellValue(cell).trim());
                }

                rows.add(data);
            }

        } catch (Exception e) {
            throw new RuntimeException("Failed reading Excel", e);
        }

        return rows;
    }

    /**
     * Extract all unique Employee SSNs from Excel file
     * Returns list of normalized SSNs (no duplicates)
     */
    public static List<String> extractEmployeeSSNs(String filePath) {
        Set<String> uniqueSSNs = new LinkedHashSet<>();
        List<Map<String, String>> rows = readEnrollmentData(filePath);
        
        for (Map<String, String> row : rows) {
            String txn = row.getOrDefault("Transaction", "");
            if (!"Employee".equalsIgnoreCase(txn)) {
                continue;  // Skip dependents
            }
            
            String ssn = DataNormalizer.normalizeSsn(row.getOrDefault("Employee SSN", ""));
            if (!ssn.isEmpty()) {
                uniqueSSNs.add(ssn);
            }
        }
        
        return new ArrayList<>(uniqueSSNs);
    }

    /**
     * Extract expected failures from Excel data.
     * Returns Map<SSN, "failed_field|expected_error_message">
     */
    public static Map<String, String> extractExpectedFailures(List<Map<String, String>> excelRows) {
        Map<String, String> expectedFailures = new HashMap<>();

        for (Map<String, String> row : excelRows) {
            String txn = getValue(row, "Transaction");
            if (!"Employee".equalsIgnoreCase(txn)) {
                continue;
            }

            String ssn = DataNormalizer.normalizeSsn(getValue(row, "Employee SSN", "SSN", "Member SSN", "Emp SSN"));
            if (ssn.isEmpty()) {
                continue;
            }

            String failedField = getValue(row,
                    "FAILED FIELD",
                    "failed_field",
                    "Failed Field",
                    "failed field");
            String expectedErrorMessage = getValue(row,
                    "Expected Error Message",
                    "expected_error_message",
                    "Expected Error Messages",
                    "expected_error_messages");

            if (!failedField.isEmpty() && !expectedErrorMessage.isEmpty()) {
                expectedFailures.put(ssn, failedField + "|" + expectedErrorMessage);
            }
        }

        return expectedFailures;
    }

    /**
     * Retrieve a row value using a list of possible header aliases.
     */
    public static String getValue(Map<String, String> row, String... aliases) {
        if (row == null || aliases == null) {
            return "";
        }

        for (String alias : aliases) {
            if (alias == null) {
                continue;
            }
            String normalizedAlias = normalizeHeader(alias);
            for (Map.Entry<String, String> entry : row.entrySet()) {
                if (normalizeHeader(entry.getKey()).equals(normalizedAlias)) {
                    return entry.getValue() == null ? "" : entry.getValue().trim();
                }
            }
        }

        return "";
    }

    private static String normalizeHeader(String header) {
        if (header == null) {
            return "";
        }
        return header.trim().toLowerCase().replaceAll("[\\s_\\-]+", "");
    }
}

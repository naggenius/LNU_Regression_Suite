package util;

import java.math.BigDecimal;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;

import org.apache.poi.ss.usermodel.DateUtil;

/**
 * Centralized data normalization utilities.
 * Used to compare Excel data against UI values with consistent formatting.
 */
public class DataNormalizer {

    // --- Field type classification ---

    public enum FieldType {
        STRING, DATE, NUMERIC, CURRENCY, CODE
    }

    /**
     * Determines how a column should be normalized based on its name.
     */
    public static FieldType resolveFieldType(String column) {
        String col = column.toLowerCase();

        if (col.equals("dob") || col.contains("date")) return FieldType.DATE;
        if (col.equals("salary")) return FieldType.CURRENCY;
        if (col.contains("division") || col.contains("class")) return FieldType.CODE;
        if (col.contains("tier") || col.contains("ppo")) return FieldType.NUMERIC;

        return FieldType.STRING;
    }

    // --- Normalization methods ---

    public static String normalizeSsn(String ssn) {
        if (ssn == null) return "";
        return ssn.replaceAll("[^0-9]", "");
    }

    public static String normalizeText(String value) {
        if (value == null) return "";
        return value.trim().toLowerCase();
    }

    /**
     * Normalize field names for comparison across Excel/UI variants.
     * Examples:
     *  - "Zip_Code" -> "zipcode"
     *  - "Zip Code" -> "zipcode"
     *  - "zip-code" -> "zipcode"
     */
    public static String normalizeFieldName(String value) {
        if (value == null) return "";
        return value.trim()
                .toLowerCase()
                .replaceAll("[\\s_\\-]+", "")
                .replaceAll("[^a-z0-9]", "");
    }

    public static String normalizeCode(String value) {
        if (value == null || value.trim().isEmpty()) return "";
        String v = value.trim();

        // Excel numeric like "1.0" → "1"
        if (v.matches("\\d+\\.0")) {
            v = v.substring(0, v.indexOf('.'));
        }
        // Remove leading zeros: "0001" → "1"
        v = v.replaceFirst("^0+(?!$)", "");
        return v;
    }

    public static String normalizeDate(String value) {
        if (value == null || value.trim().isEmpty()) return "";
        String v = value.trim();

        // Excel numeric date (serial number)
        if (v.matches("\\d+")) {
            Date excelDate = DateUtil.getJavaDate(Double.parseDouble(v));
            return new SimpleDateFormat("MM/dd/yyyy").format(excelDate);
        }

        // Try common date formats
        List<DateTimeFormatter> formats = List.of(
                DateTimeFormatter.ofPattern("M/d/yyyy"),
                DateTimeFormatter.ofPattern("MM/dd/yyyy")
        );
        for (DateTimeFormatter fmt : formats) {
            try {
                LocalDate parsed = LocalDate.parse(v, fmt);
                return parsed.format(DateTimeFormatter.ofPattern("MM/dd/yyyy"));
            } catch (Exception ignored) {
            }
        }
        return v;
    }

    public static String normalizeCurrency(String v) {
        if (v == null || v.isBlank()) return "";
        return new BigDecimal(v.replace("$", "").replace(",", ""))
                .stripTrailingZeros()
                .toPlainString();
    }

    public static String normalizeNumeric(String value) {
        if (value == null || value.isBlank()) return "";
        String trimmed = value.trim();

        if (trimmed.matches("-?\\d+(\\.\\d+)?")) {
            return new BigDecimal(trimmed).stripTrailingZeros().toPlainString();
        }
        // Not numeric (e.g. "F", "H") — return as-is
        return trimmed;
    }

    // --- Comparison ---

    /**
     * Compares two values using the appropriate normalization for the field type.
     * Returns a ComparisonResult with normalized values and match status.
     */
    public static ComparisonResult compare(FieldType type, String excelValue, String uiValue) {
        switch (type) {
            case DATE:     return ComparisonResult.of(normalizeDate(excelValue), normalizeDate(uiValue));
            case CURRENCY: return ComparisonResult.of(normalizeCurrency(excelValue), normalizeCurrency(uiValue));
            case NUMERIC:  return ComparisonResult.of(normalizeNumeric(excelValue), normalizeNumeric(uiValue));
            case CODE:     return ComparisonResult.of(normalizeCode(excelValue), normalizeCode(uiValue));
            default:       return ComparisonResult.of(normalizeText(excelValue), normalizeText(uiValue));
        }
    }

    // --- Utility ---

    public static boolean isIgnorable(String v) {
        return v == null || v.isBlank() || v.equals("12/31/1899");
    }

    public static String safe(String v) {
        return v == null ? "" : v.trim();
    }

    // --- Result holder ---

    public static class ComparisonResult {
        public final String excel;
        public final String ui;
        public final boolean matched;

        private ComparisonResult(String excel, String ui, boolean matched) {
            this.excel = excel;
            this.ui = ui;
            this.matched = matched;
        }

        public static ComparisonResult of(String excel, String ui) {
            return new ComparisonResult(excel, ui, excel.equals(ui));
        }
    }
}

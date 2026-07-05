package util;

import java.util.*;

/**
 * Dynamically detects field-to-product mappings from Excel headers.
 *
 * Safety rules:
 * 1. Prefer exact/static mappings first.
 * 2. Use keyword detection only as a fallback.
 * 3. Avoid substring collisions such as divisiondental containing "vision".
 */
public class DynamicFieldDetector {

    // Ordered product keywords (priority matters)
    private static final Map<String, String> PRODUCT_KEYWORDS = new LinkedHashMap<>();

    // Exact normalized-field mappings (highest priority)
    private static final Map<String, String> STATIC_FIELD_MAPPING = new LinkedHashMap<>();

    static {
        // Priority order: exact matches first, then keywords. Dental before Vision prevents
        // accidental matching of divisiondental as VISION because of the substring "vision" in "division".
        PRODUCT_KEYWORDS.put("dental", "DENTAL");
        PRODUCT_KEYWORDS.put("vision", "VISION");
        PRODUCT_KEYWORDS.put("std", "STD");
        PRODUCT_KEYWORDS.put("ltd", "LTD");
        PRODUCT_KEYWORDS.put("disability", "STD");
        PRODUCT_KEYWORDS.put("accident", "ACCIDENT");
        PRODUCT_KEYWORDS.put("life", "LIFE");

        // COMMON FIELDS
        STATIC_FIELD_MAPPING.put("employeessn", "COMMON");
        STATIC_FIELD_MAPPING.put("lastname", "COMMON");
        STATIC_FIELD_MAPPING.put("firstname", "COMMON");
        STATIC_FIELD_MAPPING.put("middleinitial", "COMMON");
        STATIC_FIELD_MAPPING.put("dob", "COMMON");
        STATIC_FIELD_MAPPING.put("gender", "COMMON");
        STATIC_FIELD_MAPPING.put("relationshipcode", "COMMON");
        STATIC_FIELD_MAPPING.put("hiredate", "COMMON");
        STATIC_FIELD_MAPPING.put("address1", "COMMON");
        STATIC_FIELD_MAPPING.put("address2", "COMMON");
        STATIC_FIELD_MAPPING.put("city", "COMMON");
        STATIC_FIELD_MAPPING.put("state", "COMMON");
        STATIC_FIELD_MAPPING.put("zipcode", "COMMON");
        STATIC_FIELD_MAPPING.put("departmentcode", "COMMON");
        STATIC_FIELD_MAPPING.put("salary", "COMMON");
        STATIC_FIELD_MAPPING.put("salarytype", "COMMON");

        // Dental
        STATIC_FIELD_MAPPING.put("divisiondental", "DENTAL");
        STATIC_FIELD_MAPPING.put("classdental", "DENTAL");
        STATIC_FIELD_MAPPING.put("dentaltier", "DENTAL");
        STATIC_FIELD_MAPPING.put("dentalppo", "DENTAL");

        // Vision
        STATIC_FIELD_MAPPING.put("divisionvision", "VISION");
        STATIC_FIELD_MAPPING.put("classvision", "VISION");
        STATIC_FIELD_MAPPING.put("visioncoveragetier", "VISION");
        STATIC_FIELD_MAPPING.put("visionplan", "VISION");

        // COBRA
        STATIC_FIELD_MAPPING.put("cobrastartdate", "COMMON");
        STATIC_FIELD_MAPPING.put("cobraenddate", "COMMON");

        // Basic Life / Optional Life / Accident
        STATIC_FIELD_MAPPING.put("divisionbasiclife", "LIFE");
        STATIC_FIELD_MAPPING.put("classbasiclife", "LIFE");
        STATIC_FIELD_MAPPING.put("basiclife", "LIFE");
        STATIC_FIELD_MAPPING.put("basicdependentlife", "LIFE");
        STATIC_FIELD_MAPPING.put("divisionoptionallifeadd", "LIFE");
        STATIC_FIELD_MAPPING.put("classoptionallifeadd", "LIFE");
        STATIC_FIELD_MAPPING.put("employeeoptionallife", "LIFE");
        STATIC_FIELD_MAPPING.put("spouseoptionallife", "LIFE");
        STATIC_FIELD_MAPPING.put("childoptionallife", "LIFE");

        STATIC_FIELD_MAPPING.put("divisionaccident", "ACCIDENT");
        STATIC_FIELD_MAPPING.put("groupaccidentsubcode", "ACCIDENT");
        STATIC_FIELD_MAPPING.put("groupaccidentbranch", "ACCIDENT");
        STATIC_FIELD_MAPPING.put("groupaccidenttier", "ACCIDENT");
        STATIC_FIELD_MAPPING.put("accidentoption", "ACCIDENT");
    }

    /**
     * MAIN METHOD: Dynamically detect field category from field name.
     * Uses exact/static mapping first, then keyword fallback.
     */
    public static String detectProductCategory(String fieldName) {
        String normalized = normalize(fieldName);
        if (normalized.isEmpty()) {
            return "UNKNOWN";
        }

        // STRATEGY 1: Exact/static mapping first
        String exactCategory = STATIC_FIELD_MAPPING.get(normalized);
        if (exactCategory != null) {
            log("STATIC MAPPING: Field '" + fieldName + "' → " + exactCategory);
            return exactCategory;
        }

        // STRATEGY 2: Keyword detection fallback
        String keywordCategory = detectByKeywords(normalized);
        if (!"UNKNOWN".equals(keywordCategory)) {
            log("DYNAMIC DETECTION: Field '" + fieldName + "' → " + keywordCategory + " (keyword match)");
            return keywordCategory;
        }

        // STRATEGY 3: Default to COMMON
        log("DEFAULT: Field '" + fieldName + "' → COMMON (no product keyword found)");
        return "COMMON";
    }

    private static String detectByKeywords(String normalizedFieldName) {
        for (Map.Entry<String, String> entry : PRODUCT_KEYWORDS.entrySet()) {
            if (normalizedFieldName.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return "UNKNOWN";
    }

    public static List<String> extractDetectedKeywords(String fieldName) {
        List<String> keywords = new ArrayList<>();
        String normalized = normalize(fieldName);
        for (String keyword : PRODUCT_KEYWORDS.keySet()) {
            if (normalized.contains(keyword)) {
                keywords.add(keyword);
            }
        }
        return keywords;
    }

    /**
     * Check if field is valid for selected products.
     * COMMON fields are always valid; exact selected product names are matched case-insensitively.
     */
    public static boolean isFieldValidForProducts(String fieldName, List<String> selectedProducts) {
        String category = detectProductCategory(fieldName);

        if ("COMMON".equals(category) || "UNKNOWN".equals(category)) {
            return true;
        }

        if (selectedProducts == null) {
            return false;
        }

        for (String product : selectedProducts) {
            if (product != null && product.trim().equalsIgnoreCase(category)) {
                return true;
            }
        }
        return false;
    }

    public static Map<String, String> buildDynamicFieldMapping(List<String> excelHeaders) {
        Map<String, String> fieldMapping = new LinkedHashMap<>();

        log("=== BUILDING DYNAMIC FIELD MAPPING ===");
        log("Excel Headers Found: " + excelHeaders.size());

        for (String header : excelHeaders) {
            String product = detectProductCategory(header);
            fieldMapping.put(header, product);

            List<String> keywords = extractDetectedKeywords(header);
            if (!keywords.isEmpty()) {
                log("  ✓ " + header + " → " + product + " (keywords: " + keywords + ")");
            } else {
                log("  • " + header + " → " + product);
            }
        }

        log("Total fields detected: " + fieldMapping.size());
        return fieldMapping;
    }

    public static Map<String, String> filterFailuresByProductsDynamic(
            Map<String, String> expectedFailures,
            List<String> selectedProducts) {

        Map<String, String> filtered = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : expectedFailures.entrySet()) {
            String fieldName = entry.getKey();
            String errorMessage = entry.getValue();

            String category = detectProductCategory(fieldName);

            if (isFieldValidForProducts(fieldName, selectedProducts)) {
                filtered.put(normalize(fieldName), errorMessage);
                log("KEEP: " + fieldName + " (" + category + ") for " + selectedProducts);
            } else {
                log("SKIP: " + fieldName + " (" + category + ") - not in selected products");
            }
        }

        return filtered;
    }

    public static Map<String, String> filterErrorsByProductsDynamic(
            Map<String, String> actualErrors,
            List<String> selectedProducts) {

        Map<String, String> filtered = new LinkedHashMap<>();

        for (Map.Entry<String, String> entry : actualErrors.entrySet()) {
            String fieldName = entry.getKey();
            String errorMessage = entry.getValue();

            String category = detectProductCategory(fieldName);

            if (isFieldValidForProducts(fieldName, selectedProducts)) {
                filtered.put(normalize(fieldName), errorMessage);
            } else {
                log("SKIP ERROR: " + fieldName + " (" + category + ") - not in selected products");
            }
        }

        return filtered;
    }

    public static void addProductKeyword(String keyword, String productCategory) {
        PRODUCT_KEYWORDS.put(normalize(keyword), productCategory.toUpperCase());
        log("REGISTERED NEW KEYWORD: '" + keyword + "' → " + productCategory);
    }

    public static void addStaticFieldMapping(String fieldName, String productCategory) {
        STATIC_FIELD_MAPPING.put(normalize(fieldName), productCategory.toUpperCase());
        log("REGISTERED STATIC FIELD: '" + fieldName + "' → " + productCategory);
    }

    public static List<String> getSupportedKeywords() {
        return new ArrayList<>(PRODUCT_KEYWORDS.keySet());
    }

    public static List<String> getSupportedStaticFields() {
        return new ArrayList<>(STATIC_FIELD_MAPPING.keySet());
    }

    private static String normalize(String value) {
        return DataNormalizer.normalizeFieldName(value);
    }

    private static void log(String message) {
        System.out.println("[DYNAMIC-FIELD-DETECTOR] " + message);
    }
}

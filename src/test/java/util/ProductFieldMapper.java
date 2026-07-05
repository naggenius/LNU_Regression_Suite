package util;

import java.util.*;

/**
 * Maps field names to their product categories for filtering.
 * ENHANCED with dynamic detection - can now automatically detect new fields!
 * 
 * Strategy:
 * 1. PRIMARY: DynamicFieldDetector (looks for keywords in field name)
 * 2. FALLBACK: Static mapping (for known fields)
 * 3. DEFAULT: COMMON (safe default)
 */
public class ProductFieldMapper {

    /**
     * Get product category for a field (using DYNAMIC detection first!)
     * 
     * @param fieldName - Field name (e.g., "zipCode", "vision_tier", "dentalClass")
     * @return - Product category ("COMMON", "DENTAL", "VISION", "STD", "LTD")
     */
    public static String getProductCategory(String fieldName) {
        // PRIMARY: Use dynamic detection (keyword-based)
        return DynamicFieldDetector.detectProductCategory(fieldName);
    }
    
    /**
     * Check if field is valid for selected products
     * Uses dynamic detection to categorize field
     */
    public static boolean isFieldValidForProducts(String fieldName, List<String> selectedProducts) {
        return DynamicFieldDetector.isFieldValidForProducts(fieldName, selectedProducts);
    }
    
    /**
     * Filter failures to only include fields valid for selected products
     * ENHANCED: Now uses dynamic detection!
     * 
     * @param expectedFailures - Map of field → error message
     * @param selectedProducts - List of selected products
     * @return - Filtered map with only valid fields
     */
    public static Map<String, String> filterFailuresByProducts(
            Map<String, String> expectedFailures, 
            List<String> selectedProducts) {
        return DynamicFieldDetector.filterFailuresByProductsDynamic(expectedFailures, selectedProducts);
    }
    
    /**
     * Filter actual errors to only include fields valid for selected products
     * ENHANCED: Now uses dynamic detection!
     * 
     * @param actualErrors - Map of field → error message from UI
     * @param selectedProducts - List of selected products
     * @return - Filtered map with only valid fields
     */
    public static Map<String, String> filterErrorsByProducts(
            Map<String, String> actualErrors,
            List<String> selectedProducts) {
        return DynamicFieldDetector.filterErrorsByProductsDynamic(actualErrors, selectedProducts);
    }
    
    /**
     * Get all fields for a specific product
     * Uses dynamic detection on predefined field list
     */
    public static List<String> getFieldsForProduct(String product) {
        List<String> fields = new ArrayList<>();
        String productKey = product.toUpperCase();
        
        // Scan all known static fields
        List<String> staticFields = DynamicFieldDetector.getSupportedStaticFields();
        for (String field : staticFields) {
            String category = getProductCategory(field);
            if (category.equals(productKey) || "COMMON".equals(category)) {
                fields.add(field);
            }
        }
        
        return fields;
    }
    
    /**
     * Build dynamic field mapping from Excel headers
     * This is NEW and POWERFUL! Scans actual Excel structure
     */
    public static Map<String, String> buildFieldMappingFromExcelHeaders(List<String> excelHeaders) {
        return DynamicFieldDetector.buildDynamicFieldMapping(excelHeaders);
    }
    
    /**
     * Register a new product keyword (for runtime extension)
     * Example: addProductKeyword("myproduct", "MYPRODUCT")
     * Then any field with "myproduct" in the name will auto-detect as MYPRODUCT
     */
    public static void addProductKeyword(String keyword, String productCategory) {
        DynamicFieldDetector.addProductKeyword(keyword, productCategory);
    }
    
    /**
     * Register a static field mapping (for known fields)
     * Example: addStaticFieldMapping("myfield", "MYPRODUCT")
     * Useful if field name doesn't have a keyword
     */
    public static void addStaticFieldMapping(String fieldName, String productCategory) {
        DynamicFieldDetector.addStaticFieldMapping(fieldName, productCategory);
    }
    
    /**
     * Get supported keywords
     */
    public static List<String> getSupportedKeywords() {
        return DynamicFieldDetector.getSupportedKeywords();
    }
    
    private static void log(String message) {
        System.out.println("[PRODUCT-FIELD-MAPPER] " + message);
    }
}

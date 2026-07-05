package util;

import model.StructureResponse;
import java.util.*;

/**
 * Helper class to map product names to dropdown indices.
 * Provides methods to get the dropdown index for a given product name.
 */
public class ProductMapper {

    /**
     * Get the dropdown index for a product name.
     * Index 0 is typically the placeholder ("-- Select --")
     * Indices 1+ correspond to actual products from the fixture
     * 
     * @param productName The product name (e.g., "Dental", "Vision", "STD", "LTD")
     * @param availableProducts List of available products in order
     * @return The 1-based index for the product in the dropdown
     * @throws IllegalArgumentException if product not found
     */
    public static int getDropdownIndex(String productName, List<String> availableProducts) {
        for (int i = 0; i < availableProducts.size(); i++) {
            if (availableProducts.get(i).equalsIgnoreCase(productName.trim())) {
                return i + 1; // +1 because index 0 is placeholder
            }
        }
        throw new IllegalArgumentException(
            "Product '" + productName + "' not found in available products: " + availableProducts
        );
    }

    /**
     * Extract products from comma-separated string and trim whitespace
     * 
     * @param productsString Comma-separated products (e.g., "Dental,Vision,STD")
     * @return List of product names
     */
    public static List<String> parseProductsFromString(String productsString) {
        List<String> products = new ArrayList<>();
        if (productsString == null || productsString.trim().isEmpty()) {
            return products;
        }
        
        String[] parts = productsString.split(",");
        for (String part : parts) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                products.add(trimmed);
            }
        }
        return products;
    }

    /**
     * Get available products from fixture in order
     * 
     * @return List of product names from fixture planStruct
     */
    public static List<String> getAvailableProductsFromFixture(String customerNumber) {
        List<String> products = new ArrayList<>();
        try {
            // Get structure from fixture store
            StructureResponse structure = CaseSetupFixtureStore.findStructureResponseByCaseNumber(customerNumber)
                    .orElse(null);

            if (structure == null || structure.getExperiences() == null || structure.getExperiences().isEmpty()) {
                log("WARNING: No structure found for customer " + customerNumber + " - falling back to default fixture 123456");
                structure = CaseSetupFixtureStore.findStructureResponseByCaseNumber("123456").orElse(null);
            }

            if (structure == null || structure.getExperiences() == null || structure.getExperiences().isEmpty()) {
                log("WARNING: Default fixture 123456 also missing structure");
                return products;
            }

            var experiences = structure.getExperiences();
            if (experiences.get(0).getReports() != null && !experiences.get(0).getReports().isEmpty()) {
                var reports = experiences.get(0).getReports();
                if (reports.get(0).getSubCodes() != null && !reports.get(0).getSubCodes().isEmpty()) {
                    var subCodes = reports.get(0).getSubCodes();
                    if (subCodes.get(0).getClaimBranches() != null && !subCodes.get(0).getClaimBranches().isEmpty()) {
                        var claimBranches = subCodes.get(0).getClaimBranches();
                        if (claimBranches.get(0).getPlanStruct() != null) {
                            for (var planStruct : claimBranches.get(0).getPlanStruct()) {
                                if (planStruct.getProductName() != null && !planStruct.getProductName().isEmpty()) {
                                    products.add(planStruct.getProductName());
                                }
                            }
                        }
                    }
                }
            }

            log("Available products for " + customerNumber + ": " + products);
        } catch (Exception e) {
            log("Error getting available products: " + e.getMessage());
        }

        return products;
    }

    private static void log(String message) {
        System.out.println("[PRODUCT-MAPPER] " + message);
    }
}

package validation;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds validation results for an entire customer execution.
 * Structure: Customer → Products → Employees/Dependents → Fields
 */
public class CustomerValidationResult {

    private final String customerId;
    private final String fileName;
    private final List<ProductValidationResult> productResults = new ArrayList<>();

    public CustomerValidationResult(String customerId, String fileName) {
        this.customerId = customerId;
        this.fileName = fileName;
    }

    public void addProductResult(ProductValidationResult result) {
        productResults.add(result);
    }

    public String getCustomerId() { return customerId; }
    public String getFileName() { return fileName; }
    public List<ProductValidationResult> getProductResults() { return productResults; }

    public long getTotalPass() {
        return productResults.stream().mapToLong(ProductValidationResult::getTotalPass).sum();
    }

    public long getTotalFail() {
        return productResults.stream().mapToLong(ProductValidationResult::getTotalFail).sum();
    }

    public long getTotalSkip() {
        return productResults.stream().mapToLong(ProductValidationResult::getTotalSkip).sum();
    }

    public boolean isAllPassed() {
        return getTotalFail() == 0;
    }
}

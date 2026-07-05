package validation;

import java.util.ArrayList;
import java.util.List;

/**
 * Holds validation results for a single product (Dental, Vision, Life, etc.)
 * Contains a list of member results (employees + dependents).
 */
public class ProductValidationResult {

    private final String productName;
    private final List<MemberResult> memberResults = new ArrayList<>();

    public ProductValidationResult(String productName) {
        this.productName = productName;
    }

    public void addMemberResult(MemberResult result) {
        memberResults.add(result);
    }

    public String getProductName() { return productName; }
    public List<MemberResult> getMemberResults() { return memberResults; }

    public long getTotalPass() {
        long empPass = memberResults.stream().mapToLong(MemberResult::getPassCount).sum();
        long depPass = memberResults.stream()
                .flatMap(m -> m.getDependents().stream())
                .mapToLong(MemberResult::getPassCount).sum();
        return empPass + depPass;
    }

    public long getTotalFail() {
        long empFail = memberResults.stream().mapToLong(MemberResult::getFailCount).sum();
        long depFail = memberResults.stream()
                .flatMap(m -> m.getDependents().stream())
                .mapToLong(MemberResult::getFailCount).sum();
        return empFail + depFail;
    }

    public long getTotalSkip() {
        long empSkip = memberResults.stream().mapToLong(MemberResult::getSkipCount).sum();
        long depSkip = memberResults.stream()
                .flatMap(m -> m.getDependents().stream())
                .mapToLong(MemberResult::getSkipCount).sum();
        return empSkip + depSkip;
    }

    public long getMembersPassedCount() {
        return memberResults.stream()
                .filter(m -> m.isAllPassed() && m.getDependents().stream().allMatch(MemberResult::isAllPassed))
                .count();
    }

    public long getMembersFailedCount() {
        return memberResults.stream()
                .filter(m -> !m.isAllPassed() || m.getDependents().stream().anyMatch(d -> !d.isAllPassed()))
                .count();
    }

    public boolean isAllPassed() {
        return getTotalFail() == 0;
    }
}

package validation;

import java.util.ArrayList;
import java.util.List;

/**
 * Validation result for a single member (Employee or Dependent).
 * Contains field-level results and member metadata.
 */
public class MemberResult {

    public enum MemberType { EMPLOYEE, DEPENDENT }
    public enum ValidationScenario { POSITIVE, NEGATIVE, MIXED }

    private final String ssn;
    private final String name;
    private final MemberType type;
    private final String parentSsn; // null for employees, parent SSN for dependents
    private ValidationScenario scenario = ValidationScenario.POSITIVE;
    private final List<FieldResult> fieldResults = new ArrayList<>();
    private final List<MemberResult> dependents = new ArrayList<>(); // nested dependents for employees

    public MemberResult(String ssn, String name, MemberType type, String parentSsn) {
        this.ssn = ssn;
        this.name = name;
        this.type = type;
        this.parentSsn = parentSsn;
    }

    /** Convenience: create employee result */
    public static MemberResult employee(String ssn, String name) {
        return new MemberResult(ssn, name, MemberType.EMPLOYEE, null);
    }

    /** Convenience: create employee result with validation scenario */
    public static MemberResult employee(String ssn, String name, ValidationScenario scenario) {
        MemberResult result = new MemberResult(ssn, name, MemberType.EMPLOYEE, null);
        result.setScenario(scenario);
        return result;
    }

    /** Convenience: create dependent result */
    public static MemberResult dependent(String ssn, String name, String parentSsn) {
        return new MemberResult(ssn, name, MemberType.DEPENDENT, parentSsn);
    }

    public void addFieldResult(FieldResult result) {
        fieldResults.add(result);
    }

    public void addDependent(MemberResult dependent) {
        dependents.add(dependent);
    }

    public String getSsn() { return ssn; }
    public String getName() { return name; }
    public MemberType getType() { return type; }
    public String getParentSsn() { return parentSsn; }
    public List<FieldResult> getFieldResults() { return fieldResults; }
    public List<MemberResult> getDependents() { return dependents; }

    public boolean isEmployee() { return type == MemberType.EMPLOYEE; }
    public boolean isDependent() { return type == MemberType.DEPENDENT; }

    public boolean isAllPassed() {
        return fieldResults.stream()
                .filter(f -> !f.isSkipped())
                .allMatch(FieldResult::isMatched);
    }

    public long getPassCount() {
        return fieldResults.stream().filter(f -> !f.isSkipped() && f.isMatched()).count();
    }

    public long getFailCount() {
        return fieldResults.stream().filter(f -> !f.isSkipped() && !f.isMatched()).count();
    }

    public long getSkipCount() {
        return fieldResults.stream().filter(FieldResult::isSkipped).count();
    }

    public ValidationScenario getScenario() {
        return scenario;
    }

    public void setScenario(ValidationScenario scenario) {
        this.scenario = scenario == null ? ValidationScenario.POSITIVE : scenario;
    }

    public String getScenarioLabel() {
        return scenario == null ? "POSITIVE" : scenario.name();
    }

    public String getMaskedSsn() {
        if (ssn == null || ssn.length() < 4) return "***";
        return "***-**-" + ssn.substring(ssn.length() - 4);
    }
}

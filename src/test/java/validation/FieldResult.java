package validation;

public class FieldResult {

    private final String fieldName;
    private final String excelValue;
    private final String uiValue;
    private final boolean matched;
    private final String reason;

    public FieldResult(String fieldName, String excelValue, String uiValue, boolean matched, String reason) {
        this.fieldName = fieldName;
        this.excelValue = excelValue;
        this.uiValue = uiValue;
        this.matched = matched;
        this.reason = reason;
    }

    public static FieldResult pass(String fieldName, String excelValue, String uiValue) {
        return new FieldResult(fieldName, excelValue, uiValue, true, null);
    }

    public static FieldResult fail(String fieldName, String excelValue, String uiValue) {
        return new FieldResult(fieldName, excelValue, uiValue, false, "Value mismatch");
    }

    public static FieldResult skipped(String fieldName, String reason) {
        return new FieldResult(fieldName, "", "", true, "SKIPPED: " + reason);
    }

    public String getFieldName() { return fieldName; }
    public String getExcelValue() { return excelValue; }
    public String getUiValue() { return uiValue; }
    public boolean isMatched() { return matched; }
    public String getReason() { return reason; }
    public boolean isSkipped() { return reason != null && reason.startsWith("SKIPPED"); }
}

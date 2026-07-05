package validation;

import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

import io.qameta.allure.Allure;
import validation.ExpectedFailureValidator.ValidationResult;
import java.util.Map;

/**
 * Generates Allure-based validation reports for any product.
 * Produces:
 *   1. Allure steps (visible in test case drill-down)
 *   2. HTML attachment with Customer → Employee/Dependent → Fields hierarchy
 *
 * Product-agnostic: pass any ProductValidationResult or CustomerValidationResult.
 */
public class ValidationReportManager {

    /**
     * Attaches product validation results to the current Allure test as steps + HTML table.
     * Call this from any step definition after validation completes.
     */
    public static void attachProductResults(ProductValidationResult productResult) {
        for (MemberResult member : productResult.getMemberResults()) {
            logMemberAsStep(productResult.getProductName(), member);
        }

        attachHtml(
                productResult.getProductName() + " Validation Details",
                buildProductHtml(productResult)
        );
    }

    /**
     * Attaches full customer-level results (all products) as a single HTML report.
     *
     * This intentionally emits one attachment only to avoid duplicating the same
     * product data in both product-level and customer-level reports.
     */
    public static void attachCustomerResults(CustomerValidationResult customerResult) {
        attachHtml(
                "Customer " + customerResult.getCustomerId() + " - Full Validation Report",
                buildCustomerHtml(customerResult)
        );
    }

    private static void attachHtml(String name, String html) {
        Allure.addAttachment(
                name,
                "text/html",
                new java.io.ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)),
                ".html"
        );
    }

    // ======================== ALLURE STEPS ========================

    private static void logMemberAsStep(String product, MemberResult member) {
        String label = member.isEmployee() ? "Employee" : "Dependent";
        String scenario = member.getScenarioLabel();
        String stepName = product + " | " + scenario + " | " + label + ": " + member.getName() + " (" + member.getMaskedSsn() + ")";

        if (member.isAllPassed() && member.getDependents().stream().allMatch(MemberResult::isAllPassed)) {
            long totalFields = member.getPassCount() + member.getDependents().stream().mapToLong(MemberResult::getPassCount).sum();
            Allure.step(stepName + " - PASS (" + totalFields + " fields)", () -> {
                for (MemberResult dep : member.getDependents()) {
                    String depStep = "Dependent: " + dep.getName() + " (" + dep.getMaskedSsn() + ") - PASS (" + dep.getPassCount() + " fields)";
                    Allure.step(depStep);
                }
            });
        } else {
            Allure.step(stepName + " - FAIL", () -> {
                for (FieldResult f : member.getFieldResults()) {
                    if (!f.isSkipped() && !f.isMatched()) {
                        Allure.step("MISMATCH: " + f.getFieldName() +
                                " | Excel=" + f.getExcelValue() + " | UI=" + f.getUiValue());
                    }
                }
                for (MemberResult dep : member.getDependents()) {
                    String depLabel = "Dependent: " + dep.getName() + " (" + dep.getMaskedSsn() + ")";
                    if (dep.isAllPassed()) {
                        Allure.step(depLabel + " - PASS (" + dep.getPassCount() + " fields)");
                    } else {
                        Allure.step(depLabel + " - FAIL", () -> {
                            for (FieldResult f : dep.getFieldResults()) {
                                if (!f.isSkipped() && !f.isMatched()) {
                                    Allure.step("MISMATCH: " + f.getFieldName() +
                                            " | Excel=" + f.getExcelValue() + " | UI=" + f.getUiValue());
                                }
                            }
                        });
                    }
                }
            });
        }
    }

    // ======================== HTML GENERATION ========================

    private static String buildCustomerHtml(CustomerValidationResult cr) {
        StringBuilder sb = new StringBuilder();
        sb.append(htmlHeader("Customer " + cr.getCustomerId() + " Validation Report"));
        sb.append("<div class='summary'>");
        sb.append("<h2>Customer: ").append(escapeHtml(cr.getCustomerId())).append("</h2>");
        sb.append("<p>File: <strong>").append(escapeHtml(cr.getFileName())).append("</strong></p>");
        if (util.ExecutionContext.getScenarioType() != null) {
            sb.append("<p>Scenario Type: <strong>").append(escapeHtml(util.ExecutionContext.getScenarioType())).append("</strong></p>");
        }
        if (util.ExecutionContext.getScenarioName() != null) {
            sb.append("<p>Scenario Name: <strong>").append(escapeHtml(util.ExecutionContext.getScenarioName())).append("</strong></p>");
        }
        if (util.ExecutionContext.getScenarioReason() != null) {
            sb.append("<p>Scenario Reason: <strong>").append(escapeHtml(util.ExecutionContext.getScenarioReason())).append("</strong></p>");
        }
        sb.append("<p>Generated: ").append(new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date())).append("</p>");
        sb.append(summaryBadges(cr.getTotalPass(), cr.getTotalFail(), cr.getTotalSkip()));
        sb.append("</div>");

        for (ProductValidationResult pr : cr.getProductResults()) {
            sb.append(buildProductSection(pr));
        }

        sb.append("</body></html>");
        return sb.toString();
    }

    private static String buildProductHtml(ProductValidationResult pr) {
        StringBuilder sb = new StringBuilder();
        sb.append(htmlHeader(pr.getProductName() + " Validation"));
        sb.append(buildProductSection(pr));
        sb.append("</body></html>");
        return sb.toString();
    }

    private static String buildProductSection(ProductValidationResult pr) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div class='product-section'>");
        sb.append("<h2 class='product-title'>").append(escapeHtml(pr.getProductName())).append("</h2>");
        sb.append(summaryBadges(pr.getTotalPass(), pr.getTotalFail(), pr.getTotalSkip()));
        sb.append("<p>Members validated: ").append(pr.getMemberResults().size())
                .append(" | Passed: ").append(pr.getMembersPassedCount())
                .append(" | Failed: ").append(pr.getMembersFailedCount()).append("</p>");

        for (MemberResult m : pr.getMemberResults()) {
            sb.append(buildMemberSection(m));
        }

        sb.append("</div>");
        return sb.toString();
    }

    private static String buildMemberSection(MemberResult m) {
        StringBuilder sb = new StringBuilder();
        boolean hasDependentFailures = m.getDependents().stream().anyMatch(d -> !d.isAllPassed());
        String statusClass = (m.isAllPassed() && !hasDependentFailures) ? "pass" : "fail";
        String typeLabel = m.isEmployee() ? "Employee" : "Dependent";

        sb.append("<details class='member ").append(statusClass).append("'>");
        sb.append("<summary class='member-header'>");
        sb.append("<span class='badge-").append(statusClass).append("'>").append(statusClass.toUpperCase()).append("</span> ");
        sb.append(typeLabel).append(": <strong>").append(escapeHtml(m.getName())).append("</strong> (").append(escapeHtml(m.getMaskedSsn())).append(")");
        sb.append(" — ").append(m.getPassCount()).append(" pass, ").append(m.getFailCount()).append(" fail, ").append(m.getSkipCount()).append(" skip");
        if (!m.getDependents().isEmpty()) {
            sb.append(" | ").append(m.getDependents().size()).append(" dependent(s)");
        }
        sb.append("</summary>");

        sb.append("<table class='field-table'>");
        sb.append("<tr><th>Field</th><th>Excel</th><th>UI</th><th>Status</th><th>Details</th></tr>");

        for (FieldResult f : m.getFieldResults()) {
            String rowClass = f.isSkipped() ? "skip" : (f.isMatched() ? "pass" : "fail");
            sb.append("<tr class='").append(rowClass).append("'>");
            sb.append("<td>").append(escapeHtml(f.getFieldName())).append("</td>");
            sb.append("<td>").append(escapeHtml(f.getExcelValue())).append("</td>");
            sb.append("<td>").append(escapeHtml(f.getUiValue())).append("</td>");
            sb.append("<td class='status-").append(rowClass).append("'>");
            if (f.isSkipped()) sb.append("SKIP");
            else if (f.isMatched()) sb.append("PASS");
            else sb.append("FAIL");
            sb.append("</td>");
            sb.append("<td>").append(escapeHtml(f.getReason() == null ? "" : f.getReason())).append("</td>");
            sb.append("</tr>");
        }

        sb.append("</table>");

        if (!m.getDependents().isEmpty()) {
            sb.append("<div class='dependents-section'>");
            sb.append("<h4 style='margin:12px 0 6px 16px;color:#2c3e50;'>Dependents (").append(m.getDependents().size()).append(")</h4>");
            for (MemberResult dep : m.getDependents()) {
                sb.append(buildDependentSection(dep));
            }
            sb.append("</div>");
        }

        sb.append("</details>");
        return sb.toString();
    }

    private static String buildDependentSection(MemberResult dep) {
        StringBuilder sb = new StringBuilder();
        String statusClass = dep.isAllPassed() ? "pass" : "fail";

        sb.append("<details class='member dependent-nested ").append(statusClass).append("' style='margin-left:24px;'>");
        sb.append("<summary class='member-header'>");
        sb.append("<span class='badge-").append(statusClass).append("'>").append(statusClass.toUpperCase()).append("</span> ");
        sb.append("Dependent: <strong>").append(escapeHtml(dep.getName())).append("</strong> (").append(escapeHtml(dep.getMaskedSsn())).append(")");
        sb.append(" — ").append(dep.getPassCount()).append(" pass, ").append(dep.getFailCount()).append(" fail, ").append(dep.getSkipCount()).append(" skip");
        sb.append("</summary>");

        sb.append("<table class='field-table'>");
        sb.append("<tr><th>Field</th><th>Excel</th><th>UI</th><th>Status</th><th>Details</th></tr>");

        for (FieldResult f : dep.getFieldResults()) {
            String rowClass = f.isSkipped() ? "skip" : (f.isMatched() ? "pass" : "fail");
            sb.append("<tr class='").append(rowClass).append("'>");
            sb.append("<td>").append(escapeHtml(f.getFieldName())).append("</td>");
            sb.append("<td>").append(escapeHtml(f.getExcelValue())).append("</td>");
            sb.append("<td>").append(escapeHtml(f.getUiValue())).append("</td>");
            sb.append("<td class='status-").append(rowClass).append("'>");
            if (f.isSkipped()) sb.append("SKIP");
            else if (f.isMatched()) sb.append("PASS");
            else sb.append("FAIL");
            sb.append("</td>");
            sb.append("<td>").append(escapeHtml(f.getReason() == null ? "" : f.getReason())).append("</td>");
            sb.append("</tr>");
        }

        sb.append("</table></details>");
        return sb.toString();
    }

    private static String summaryBadges(long pass, long fail, long skip) {
        return "<div class='badges'>" +
                "<span class='badge-pass'>" + pass + " PASS</span> " +
                "<span class='badge-fail'>" + fail + " FAIL</span> " +
                "<span class='badge-skip'>" + skip + " SKIP</span>" +
                "</div>";
    }

    private static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }

    private static String normalizeMessage(String message) {
        if (message == null) {
            return "";
        }
        return message.trim().replaceAll("\\s+", " ").toLowerCase();
    }

    private static String htmlHeader(String title) {
        return "<!DOCTYPE html><html><head><meta charset='UTF-8'><title>" + escapeHtml(title) + "</title>" +
                "<style>" +
                "body{font-family:'Segoe UI',sans-serif;margin:20px;background:#f8f9fa}" +
                ".summary{background:#fff;padding:20px;border-radius:8px;box-shadow:0 2px 4px rgba(0,0,0,.1);margin-bottom:20px}" +
                ".failure-banner{background:#fff3cd;border:1px solid #f0ad4e;color:#7a4f00;padding:12px 14px;border-radius:8px;margin:12px 0;font-weight:600;line-height:1.5}" +
                ".product-section{background:#fff;padding:20px;border-radius:8px;box-shadow:0 2px 4px rgba(0,0,0,.1);margin-bottom:20px}" +
                ".product-title{color:#2c3e50;border-bottom:2px solid #3498db;padding-bottom:8px}" +
                ".badges{margin:10px 0}" +
                ".badge-pass{background:#27ae60;color:#fff;padding:4px 12px;border-radius:12px;font-size:13px;margin-right:6px}" +
                ".badge-fail{background:#e74c3c;color:#fff;padding:4px 12px;border-radius:12px;font-size:13px;margin-right:6px}" +
                ".badge-skip{background:#95a5a6;color:#fff;padding:4px 12px;border-radius:12px;font-size:13px}" +
                "details.member{margin:10px 0;border:1px solid #ddd;border-radius:6px;overflow:hidden}" +
                "details.member.pass{border-left:4px solid #27ae60}" +
                "details.member.fail{border-left:4px solid #e74c3c}" +
                ".member-header{padding:12px 16px;cursor:pointer;background:#fafafa;font-size:14px}" +
                ".member-header:hover{background:#f0f0f0}" +
                ".field-table{width:100%;border-collapse:collapse;margin:0}" +
                ".field-table th{background:#34495e;color:#fff;padding:8px 12px;text-align:left;font-size:13px}" +
                ".field-table td{padding:6px 12px;border-bottom:1px solid #eee;font-size:13px}" +
                "tr.pass td{background:#f0fff0}" +
                "tr.fail td{background:#fff0f0}" +
                "tr.fail td.status-fail{background:#ffd6d6;color:#b00020;font-weight:700}" +
                "tr.skip td{background:#f9f9f9;color:#888}" +
                ".status-pass{color:#27ae60;font-weight:bold}" +
                ".status-fail{color:#e74c3c;font-weight:bold}" +
                ".status-skip{color:#95a5a6}" +
                "</style></head><body>";
    }

    /**
     * Attach a dedicated expected-failure section for a red row.
     */
    public static void attachExpectedFailureResult(String ssn,
                                                   Map<String, String> expectedFailures,
                                                   Map<String, String> actualErrors,
                                                   ValidationResult result,
                                                   List<String> selectedProducts) {
        String html = buildExpectedFailureHtml(ssn, expectedFailures, actualErrors, result, selectedProducts);
        Allure.addAttachment(
                "Expected Failure Validation - " + ssn,
                "text/html",
                new java.io.ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)),
                ".html"
        );
    }

    /**
     * Attach a grouped customer view of all expected-failure rows.
     */
    public static void attachCustomerExpectedFailureResults(String customerId,
                                                            List<ExpectedFailureRecord> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        String html = buildCustomerExpectedFailureHtml(customerId, records);
        Allure.addAttachment(
                "Customer Expected Failure Summary - " + customerId,
                "text/html",
                new java.io.ByteArrayInputStream(html.getBytes(StandardCharsets.UTF_8)),
                ".html"
        );
    }

    public static final class ExpectedFailureRecord {
        private final String ssn;
        private final Map<String, String> expectedFailures;
        private final Map<String, String> actualErrors;
        private final ValidationResult result;
        private final List<String> selectedProducts;

        public ExpectedFailureRecord(String ssn,
                                     Map<String, String> expectedFailures,
                                     Map<String, String> actualErrors,
                                     ValidationResult result,
                                     List<String> selectedProducts) {
            this.ssn = ssn;
            this.expectedFailures = expectedFailures;
            this.actualErrors = actualErrors;
            this.result = result;
            this.selectedProducts = selectedProducts;
        }

        public String getSsn() { return ssn; }
        public Map<String, String> getExpectedFailures() { return expectedFailures; }
        public Map<String, String> getActualErrors() { return actualErrors; }
        public ValidationResult getResult() { return result; }
        public List<String> getSelectedProducts() { return selectedProducts; }
    }

    private static String buildCustomerExpectedFailureHtml(String customerId,
                                                           List<ExpectedFailureRecord> records) {
        StringBuilder sb = new StringBuilder();
        sb.append(htmlHeader("Customer Expected Failure Summary - " + customerId));
        sb.append("<div class='summary'>");
        sb.append("<h2>Customer Expected Failure Summary</h2>");
        sb.append("<p>Customer: <strong>").append(escapeHtml(customerId)).append("</strong></p>");
        if (util.ExecutionContext.getScenarioType() != null) {
            sb.append("<p>Scenario Type: <strong>").append(escapeHtml(util.ExecutionContext.getScenarioType())).append("</strong></p>");
        }
        if (util.ExecutionContext.getScenarioName() != null) {
            sb.append("<p>Scenario Name: <strong>").append(escapeHtml(util.ExecutionContext.getScenarioName())).append("</strong></p>");
        }
        if (util.ExecutionContext.getScenarioReason() != null) {
            sb.append("<p>Scenario Reason: <strong>").append(escapeHtml(util.ExecutionContext.getScenarioReason())).append("</strong></p>");
        }
        sb.append("<p>Failing employee SSNs: <strong>").append(records.size()).append("</strong></p>");

        long passed = records.stream().filter(r -> r.getResult() != null && r.getResult().passed).count();
        long failed = records.size() - passed;
        long extra = records.stream().mapToLong(r -> r.getResult() == null ? 0 : r.getResult().unexpectedFields.size()).sum();
        long missing = records.stream().mapToLong(r -> r.getResult() == null ? 0 : r.getResult().missingFields.size()).sum();

        sb.append("<div class='failure-banner'>");
        sb.append("<strong>Customer Failure Overview</strong><br/>");
        sb.append("Rows processed: ").append(records.size()).append("<br/>");
        sb.append("Rows passed: ").append(passed).append("<br/>");
        sb.append("Rows failed: ").append(failed).append("<br/>");
        sb.append("Total missing expected fields: ").append(missing).append("<br/>");
        sb.append("Total extra UI errors: ").append(extra).append("<br/>");
        sb.append("</div>");
        sb.append("</div>");

        for (ExpectedFailureRecord record : records) {
            boolean recordPassed = record.getResult() != null && record.getResult().passed;
            String statusClass = recordPassed ? "pass" : "fail";
            sb.append("<details class='member ").append(statusClass).append("'>");
            sb.append("<summary class='member-header'>");
            sb.append("<span class='badge-").append(statusClass).append("'>SSN ").append(escapeHtml(record.getSsn())).append("</span> ");
            sb.append("Expected Failure Details");
            sb.append("</summary>");
            sb.append(renderExpectedFailureBody(record.getSsn(), record.getExpectedFailures(), record.getActualErrors(), record.getResult(), record.getSelectedProducts()));
            sb.append("</details>");
        }

        sb.append("</div></body></html>");
        return sb.toString();
    }

    private static String renderExpectedFailureBody(String ssn,
                                                    Map<String, String> expectedFailures,
                                                    Map<String, String> actualErrors,
                                                    ValidationResult result,
                                                    List<String> selectedProducts) {
        StringBuilder sb = new StringBuilder();
        sb.append("<div style='padding:12px 16px;'>");
        sb.append("<p><strong>Employee SSN:</strong> ").append(escapeHtml(ssn)).append("</p>");
        sb.append("<p><strong>Selected Products:</strong> ").append(escapeHtml(String.valueOf(selectedProducts))).append("</p>");
        sb.append("<p><strong>Summary:</strong> ").append(escapeHtml(result == null ? "" : result.summary)).append("</p>");
        sb.append("<table class='field-table'>");
        sb.append("<tr><th>Field</th><th>Expected Message</th><th>Actual Message</th><th>Status</th></tr>");

        for (Map.Entry<String, String> entry : expectedFailures.entrySet()) {
            String field = entry.getKey();
            String expectedMessage = entry.getValue();
            String actualMessage = actualErrors.getOrDefault(field, "");
            boolean matched = actualErrors.containsKey(field) && normalizeMessage(expectedMessage).equals(normalizeMessage(actualMessage));
            String rowClass = matched ? "pass" : "fail";
            sb.append("<tr class='").append(rowClass).append("'>");
            sb.append("<td>").append(escapeHtml(field)).append("</td>");
            sb.append("<td>").append(escapeHtml(expectedMessage)).append("</td>");
            sb.append("<td>").append(escapeHtml(actualMessage)).append("</td>");
            sb.append("<td class='status-").append(rowClass).append("'>").append(matched ? "PASS" : "FAIL").append("</td>");
            sb.append("</tr>");
        }

        if (result != null && !result.unexpectedFields.isEmpty()) {
            sb.append("</table>");
            sb.append("<div class='failure-banner' style='margin-top:18px;'>");
            sb.append("<strong>Extra UI Errors</strong><br/>");
            sb.append("These errors were present in the UI but not listed in Excel's FAILED FIELD / Expected Error Message columns.");
            sb.append("</div>");
            sb.append("<table class='field-table'>");
            sb.append("<tr><th>Unexpected Field</th><th>Actual Message</th></tr>");
            for (String unexpected : result.unexpectedFields) {
                sb.append("<tr class='fail'>");
                sb.append("<td>").append(escapeHtml(unexpected)).append("</td>");
                sb.append("<td>").append(escapeHtml(actualErrors.getOrDefault(unexpected, ""))).append("</td>");
                sb.append("</tr>");
            }
        }

        sb.append("</table></div>");
        return sb.toString();
    }

    private static String buildExpectedFailureHtml(String ssn,
                                                   Map<String, String> expectedFailures,
                                                   Map<String, String> actualErrors,
                                                   ValidationResult result,
                                                   List<String> selectedProducts) {
        StringBuilder sb = new StringBuilder();
        sb.append(htmlHeader("Expected Failure Validation - " + ssn));
        sb.append("<div class='summary'>");
        sb.append("<h2>Expected Failure Validation</h2>");
        sb.append("<div class='failure-banner'>");
        sb.append("<strong>Validation Summary</strong><br/>");
        sb.append("Expected fields: ").append(expectedFailures.size()).append("<br/>");
        sb.append("Actual UI errors: ").append(actualErrors.size()).append("<br/>");
        sb.append("Matched expected: ").append(expectedFailures.size() - result.missingFields.size() - result.mismatchedMessages.size()).append("<br/>");
        sb.append("Missing expected: ").append(result.missingFields.size()).append("<br/>");
        sb.append("Extra UI errors: ").append(result.unexpectedFields.size()).append("<br/>");
        sb.append("</div>");
        sb.append("<p>Employee SSN: <strong>").append(escapeHtml(ssn)).append("</strong></p>");
        sb.append("<p>Selected Products: <strong>").append(escapeHtml(String.valueOf(selectedProducts))).append("</strong></p>");
        sb.append("<p><strong>Summary:</strong> ").append(escapeHtml(result.summary)).append("</p>");
        sb.append("</div>");

        sb.append("<div class='product-section'>");
        sb.append("<h3 class='product-title'>Expected vs Actual Errors</h3>");
        sb.append("<table class='field-table'>");
        sb.append("<tr><th>Field</th><th>Expected Message</th><th>Actual Message</th><th>Status</th></tr>");

        for (Map.Entry<String, String> entry : expectedFailures.entrySet()) {
            String field = entry.getKey();
            String expectedMessage = entry.getValue();
            String actualMessage = actualErrors.getOrDefault(field, "");
            boolean matched = actualErrors.containsKey(field) && normalizeMessage(expectedMessage).equals(normalizeMessage(actualMessage));
            String rowClass = matched ? "pass" : "fail";
            sb.append("<tr class='").append(rowClass).append("'>");
            sb.append("<td>").append(escapeHtml(field)).append("</td>");
            sb.append("<td>").append(escapeHtml(expectedMessage)).append("</td>");
            sb.append("<td>").append(escapeHtml(actualMessage)).append("</td>");
            sb.append("<td class='status-").append(rowClass).append("'>").append(matched ? "PASS" : "FAIL").append("</td>");
            sb.append("</tr>");
        }

        if (!result.unexpectedFields.isEmpty()) {
            sb.append("</table>");
            sb.append("<div class='failure-banner' style='margin-top:18px;'>");
            sb.append("<strong>Extra UI Errors That Caused Test Failure</strong><br/>");
            sb.append("These errors were present in the UI but not listed in Excel's FAILED FIELD / Expected Error Message columns.");
            sb.append("</div>");
            sb.append("<table class='field-table'>");
            sb.append("<tr><th>Unexpected Field</th><th>Actual Message</th></tr>");
            for (String unexpected : result.unexpectedFields) {
                sb.append("<tr class='fail'>");
                sb.append("<td>").append(escapeHtml(unexpected)).append("</td>");
                sb.append("<td>").append(escapeHtml(actualErrors.getOrDefault(unexpected, ""))).append("</td>");
                sb.append("</tr>");
            }
        }

        sb.append("</table></div>");
        sb.append("</body></html>");
        return sb.toString();
    }

    /** Legacy — no-op now (Allure handles flush automatically) */
    public static void flush() { }

    /** Legacy — Allure manages report lifecycle, so this just sets labels */
    public static void initReport(String customerNumber) {
        Allure.label("customer", customerNumber);
        Allure.parameter("Customer Number", customerNumber);
    }
}

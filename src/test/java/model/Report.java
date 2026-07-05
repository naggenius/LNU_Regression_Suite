package model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Report {
    private String reportNumber;
    private String reportStatus;
    private List<SubCode> subCodes;

    public Report() {}

    public String getReportNumber() { return reportNumber; }
    public void setReportNumber(String reportNumber) { this.reportNumber = reportNumber; }

    public String getReportStatus() { return reportStatus; }
    public void setReportStatus(String reportStatus) { this.reportStatus = reportStatus; }

    public List<SubCode> getSubCodes() { return subCodes; }
    public void setSubCodes(List<SubCode> subCodes) { this.subCodes = subCodes; }
}

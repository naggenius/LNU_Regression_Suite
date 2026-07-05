package model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class PlanStruct {
    private String productName;
    private String planStatus;
    private String dhmoStateCode;
    private String benefitCode;
    private String multipleVisionOption;
    private String experienceNumber;
    private String reportNumber;

    public PlanStruct() {}

    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }

    public String getPlanStatus() { return planStatus; }
    public void setPlanStatus(String planStatus) { this.planStatus = planStatus; }

    public String getDhmoStateCode() { return dhmoStateCode; }
    public void setDhmoStateCode(String dhmoStateCode) { this.dhmoStateCode = dhmoStateCode; }

    public String getBenefitCode() { return benefitCode; }
    public void setBenefitCode(String benefitCode) { this.benefitCode = benefitCode; }

    public String getMultipleVisionOption() { return multipleVisionOption; }
    public void setMultipleVisionOption(String multipleVisionOption) { this.multipleVisionOption = multipleVisionOption; }

    public String getExperienceNumber() { return experienceNumber; }
    public void setExperienceNumber(String experienceNumber) { this.experienceNumber = experienceNumber; }

    public String getReportNumber() { return reportNumber; }
    public void setReportNumber(String reportNumber) { this.reportNumber = reportNumber; }
}

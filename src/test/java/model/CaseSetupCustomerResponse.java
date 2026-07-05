package model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public class CaseSetupCustomerResponse {

    private String caseNumber;
    private String customerStatusCode;
    private String structureStatusCode;
    private String billingStatusCode;
    private String caseEffectiveDate;
    private String customerName;

    public CaseSetupCustomerResponse() {}

    public String getCaseNumber() { return caseNumber; }
    public void setCaseNumber(String caseNumber) { this.caseNumber = caseNumber; }

    public String getCustomerStatusCode() { return customerStatusCode; }
    public void setCustomerStatusCode(String customerStatusCode) { this.customerStatusCode = customerStatusCode; }

    public String getStructureStatusCode() { return structureStatusCode; }
    public void setStructureStatusCode(String structureStatusCode) { this.structureStatusCode = structureStatusCode; }

    public String getBillingStatusCode() { return billingStatusCode; }
    public void setBillingStatusCode(String billingStatusCode) { this.billingStatusCode = billingStatusCode; }

    public String getCaseEffectiveDate() { return caseEffectiveDate; }
    public void setCaseEffectiveDate(String caseEffectiveDate) { this.caseEffectiveDate = caseEffectiveDate; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }
}

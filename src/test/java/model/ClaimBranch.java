package model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class ClaimBranch {
    private String claimBranchCode;
    private String claimBranchName;
    private String claimBranchStatus;
    private List<PlanStruct> planStruct;

    public ClaimBranch() {}

    public String getClaimBranchCode() { return claimBranchCode; }
    public void setClaimBranchCode(String claimBranchCode) { this.claimBranchCode = claimBranchCode; }

    public String getClaimBranchName() { return claimBranchName; }
    public void setClaimBranchName(String claimBranchName) { this.claimBranchName = claimBranchName; }

    public String getClaimBranchStatus() { return claimBranchStatus; }
    public void setClaimBranchStatus(String claimBranchStatus) { this.claimBranchStatus = claimBranchStatus; }

    public List<PlanStruct> getPlanStruct() { return planStruct; }
    public void setPlanStruct(List<PlanStruct> planStruct) { this.planStruct = planStruct; }
}

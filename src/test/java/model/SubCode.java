package model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class SubCode {
    private String subCode;
    private String subCodeStatus;
    private List<ClaimBranch> claimBranches;

    public SubCode() {}

    public String getSubCode() { return subCode; }
    public void setSubCode(String subCode) { this.subCode = subCode; }

    public String getSubCodeStatus() { return subCodeStatus; }
    public void setSubCodeStatus(String subCodeStatus) { this.subCodeStatus = subCodeStatus; }

    public List<ClaimBranch> getClaimBranches() { return claimBranches; }
    public void setClaimBranches(List<ClaimBranch> claimBranches) { this.claimBranches = claimBranches; }
}

package model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public class Experience {
    private String experienceNumber;
    private String experienceName;
    private String experienceStatus;
    private List<Report> reports;

    public Experience() {}

    public String getExperienceNumber() { return experienceNumber; }
    public void setExperienceNumber(String experienceNumber) { this.experienceNumber = experienceNumber; }

    public String getExperienceName() { return experienceName; }
    public void setExperienceName(String experienceName) { this.experienceName = experienceName; }

    public String getExperienceStatus() { return experienceStatus; }
    public void setExperienceStatus(String experienceStatus) { this.experienceStatus = experienceStatus; }

    public List<Report> getReports() { return reports; }
    public void setReports(List<Report> reports) { this.reports = reports; }
}

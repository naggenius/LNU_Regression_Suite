@Regression
Feature: Enrollment File Upload and Data Validation

  As an enrollment administrator
  I want to upload enrollment files and validate all employee and product data
  So that I can ensure data integrity between the source Excel and the WebIntake UI

  Background:
    Given user is on login page

  @Regression @FailureValidation
  Scenario Outline: Validate expected field failures for "<customerNumber>" with "<products>"
    Given Case Setup customer "<customerNumber>" is approved
    When user enters customer number "<customerNumber>"
    Then user should be logged in successfully
    When user fills and submits the coversheet with products "<products>"
    When user uploads enrolment file "<fileName>"
    Then uploaded file should upload with Success status
    When user clicks on View Employees for the uploaded file
    Then all enrollment data in UI should match the Excel file for "<scenarioType>" scenario

    Examples:
      | customerNumber | products | fileName                               | scenarioType |   
      | 7878787        | Dental   | Dental-vision-with-failures.xlsx        | Positive     |  
      | 7878788        | Dental   | Dental-vision-updated-automation2.xlsx   | Negative     | 
      | 7878789        | Dental   | Dental-vision-updated-automation 3.xlsx  | Negative     |
      | 7878790        | Dental   | Dental-vision-with-failures.xlsx        | Positive     |

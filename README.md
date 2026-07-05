# Enrollment WebIntake - Automation Tests

Selenium + Cucumber BDD automation suite for MetLife Enrollment WebIntake application.  
Validates file upload processing and product data integrity between source Excel files and the WebIntake UI.

## Tech Stack

| Component | Version |
|-----------|---------|
| Java | 21 |
| Selenium | 4.18.1 |
| Cucumber | 7.14.0 |
| Cucumber-Spring | 7.14.0 |
| Spring Boot | 3.3.0 (DI + profiles + `application.properties`) |
| JUnit | 4.13.2 |
| Apache POI | 5.2.5 |
| REST Assured | 5.3.0 (Case Setup API calls) |
| Jackson | 2.15.2 (fixture / response binding) |
| ExtentReports | 5.1.1 |
| Allure Report | 2.25.0 |
| Maven Surefire | 3.2.5 |
| Browser | Microsoft Edge (driver auto-managed by Selenium Manager) |

## Project Structure

The suite is wired through **Spring Boot** for dependency injection, `application.properties`
loading, and environment profiles. Cucumber is bridged to Spring via `cucumber-spring`.

```
src/test/
├── java/
│   ├── config/
│   │   └── TestApplication.java         # @SpringBootApplication (scans "util" for beans)
│   ├── hooks/
│   │   └── TestEnvLoader.java           # @BeforeAll — loads .env into system properties
│   ├── runner/
│   │   └── TestRunner.java              # Cucumber runner (glue=steps, Allure plugin)
│   ├── steps/
│   │   ├── CucumberSpringContextConfig.java # @CucumberContextConfiguration + @SpringBootTest
│   │   ├── Hooks.java                   # Browser lifecycle and per-scenario setup
│   │   ├── CaseSetupSteps.java          # Case Setup approval check
│   │   ├── LoginAndCoversheetSteps.java # Login + coversheet submission
│   │   ├── FileUploadSteps.java         # Upload + status polling + view employees
│   │   └── DataValidationSteps.java     # Full UI/Excel validation + negative reporting
│   ├── pages/
│   │   ├── UploadedFilesPage.java       # Dynamic View Employees button by filename
│   │   └── EmployeeTableHelper.java     # Employee row/dependent row helpers
│   ├── model/                           # Jackson-bound Case Setup API/fixture models
│   │   ├── CaseSetupCustomerResponse.java
│   │   ├── StructureResponse.java
│   │   ├── Experience.java
│   │   ├── Report.java
│   │   ├── SubCode.java
│   │   ├── ClaimBranch.java
│   │   └── PlanStruct.java
│   ├── util/
│   │   ├── BrowserHelper.java           # Reusable wait/click/type helpers
│   │   ├── CaseSetupApiClient.java      # Live Case Setup call + fixture fallback
│   │   ├── CaseSetupFixtureStore.java   # Customer fixture loader
│   │   ├── ConfigReader.java            # @Component backed by Spring Environment
│   │   ├── DataNormalizer.java          # Field normalization (SSN, dates, currency)
│   │   ├── DynamicFieldDetector.java    # Auto-detect product fields
│   │   ├── ErrorCollector.java          # UI error tooltip/cell collection
│   │   ├── ExcelReader.java             # Apache POI Excel parsing
│   │   ├── ExcelUtils.java              # Upload/validation path resolution
│   │   ├── ExecutionContext.java        # Shared runtime state
│   │   ├── ProductFieldMapper.java      # Filter errors/failures by selected products
│   │   ├── ProductMapper.java           # Coversheet product mapping
│   │   ├── TestContext.java             # Test context container
│   │   └── ValidationService.java       # Main employee/dependent validation engine
│   └── validation/
│       ├── ExpectedFailureValidator.java
│       ├── ValidationReportManager.java # Allure HTML report attachments
│       ├── CustomerValidationResult.java
│       ├── ProductValidationResult.java
│       ├── MemberResult.java            # Employee/Dependent result with fields
│       └── FieldResult.java
└── resources/
    ├── application.properties           # Base config + UI locators (shared defaults)
    ├── application-dev.properties        # dev overrides (app.url, upload.file.path)
    ├── application-int.properties        # int overrides
    ├── application-qa.properties         # qa overrides
    ├── features/
    │   └── enrollment-validation.feature # BDD scenarios
    ├── fixtures/
    │   └── case-setup/                  # Case Setup JSON fixtures
    └── testdata/                         # Excel upload files, per env
        ├── dev/
        ├── int/
        └── qa/
```

> A repo-root `.env` (optional) is loaded by `TestEnvLoader` before the Spring context
> starts, so its values are visible as system properties and override `application*.properties`.

## Test Scenario

A single unified `Scenario Outline` handles the entire enrollment validation flow and is
driven by an `Examples` table. Each row sets the `scenarioType` column to `Positive` or
`Negative`, which selects how the UI is compared against the Excel.

| Tag | Scenario | Description |
|-----|----------|-------------|
| @Regression @FailureValidation | Validate expected field failures for "customerNumber" with "products" | Login → coversheet → upload → verify Success → view employees → validate all employees + dependents for the given `scenarioType` |

The scenario is **generic** — it auto-detects which products (Dental, Vision, Life, Disability) are present in the Excel by checking column headers, then validates all of them in one pass.

The final step is parameterized on scenario type:
`Then all enrollment data in UI should match the Excel file for "<scenarioType>" scenario`.

**What gets validated in a single run:**
- Employee core fields (SSN, name, DOB, gender, hire date, address, salary, etc.)
- All product fields detected from Excel (Division, Class, Tier, Plan for each product)
- Dependents (expands each employee row, matches by name, validates demographics)
- Negative expected failures when the Excel row contains `FAILED FIELD` / `Expected Error Message`

**Negative scenario behavior:**
- Reads **all employee SSNs** from the Excel file
- Validates each employee row independently
- Collects row errors from the UI (red row / tooltip / inline error cells)
- Produces a grouped customer-level negative report

All results are collected (no fail-fast) and reported in Allure with hierarchy:
**Customer → Product → Employee/Dependent → Fields**

Scenarios are parameterized via `Examples` tables in the feature file.

## End-to-End Walkthrough

Here is what happens when the main scenario runs:

1. **Test context bootstraps** — `TestEnvLoader` loads the optional `.env`, then `CucumberSpringContextConfig` starts the Spring Boot context (`TestApplication`) so beans like `ConfigReader` resolve config from Spring's `Environment` (system props → env vars → `application-{profile}.properties` → `application.properties`).
2. **Browser starts** via `Hooks.java` and opens the app URL.
3. **Case Setup approval** runs in `CaseSetupSteps.java` using `CaseSetupApiClient.java` (live REST Assured call or fixture fallback, deserialized into `model/` POJOs).
4. **Login** is completed in `LoginAndCoversheetSteps.java` by entering the customer number.
5. **Coversheet fields** are filled from the fixture-backed input and the selected products are stored in `ExecutionContext`.
6. **Enrollment file upload** happens in `FileUploadSteps.java`, which resolves the Excel file path (under the active env's `testdata/{env}` folder) and uploads it.
7. **Upload status** is polled until the file reaches `Success`.
8. **View Employees** is clicked using the uploaded filename so the correct file row is opened.
9. **Excel data is read** by `ExcelReader.java` and employee SSNs are extracted dynamically.
10. **UI validation** is performed by `ValidationService.java`:
   - employee rows are matched by SSN
   - dependents are expanded and validated by name
   - `Positive` rows compare UI values against Excel values
   - `Negative` rows compare UI errors against `FAILED FIELD` / `Expected Error Message`
11. **Results are collected** in `MemberResult`, `ProductValidationResult`, and `CustomerValidationResult`.
12. **Allure report attachments** are created by `ValidationReportManager.java`.

### Reporting outcome

- **Customer Validation Report** shows the full validation hierarchy:
  - Customer metadata
  - Product sections
  - Employee/dependent drill-downs
- **Customer Expected Failure Summary** is generated for negative scenarios and includes all employee SSNs from the Excel file.
- Summary tables were removed to keep the report focused on the detailed drill-down sections.

## Running Tests

Environment is selected with a Maven profile (`-Pdev` / `-Pint` / `-Pqa`), which activates
the matching Spring profile and its `application-{env}.properties` (and `testdata/{env}`).
Without a profile, the base `application.properties` defaults (qa) are used.

```bash
# Run all @Regression tests against QA
mvn clean test -Pqa

# Run against dev / int
mvn clean test -Pdev
mvn clean test -Pint

# Select the Spring profile directly (alternative to -P)
mvn clean test "-Dspring.profiles.active=qa"

# Run with a specific Cucumber tag
mvn test "-Dcucumber.filter.tags=@FailureValidation"

# Run only Case Setup diagnostic scenarios
mvn test -Pcase-setup
```

## Allure Reporting

Tests produce Allure results in `target/allure-results/`.

```bash
# Generate report using bundled Allure CLI
.\.allure\allure-2.25.0\bin\allure.bat generate target/allure-results --clean -o target/allure-report

# Open report in browser (starts local HTTP server)
.\.allure\allure-2.25.0\bin\allure.bat open target/allure-report

# Or use Maven plugin
mvn io.qameta.allure:allure-maven:2.12.0:serve
```

> **Note:** Do NOT open `index.html` directly via file:// — Allure requires an HTTP server to load JSON data.

The report includes:
- Test execution timeline and duration charts
- Pass/fail breakdown per scenario
- Attached HTML validation details per employee/dependent
- Customer-level summary and negative-failure summary attachments

### Current report structure

- **Customer Validation Report**
  - Customer metadata
  - Scenario metadata
  - Product sections
  - Employee/dependent detail sections

- **Customer Expected Failure Summary**
  - One grouped report for all employee SSNs in the Excel file
  - Per-SSN expected vs actual error comparison
  - Pass/fail status per negative row

### Removed from report

To keep the report cleaner, the following summary tables were removed:
- Employee Row Summary
- Customer → SSN Overview

The detailed employee and dependent sections remain available for drill-down.

## Adding a New Product Validation

The suite now uses `ValidationService` + `DynamicFieldDetector` + `ProductFieldMapper` for product-aware validation.

To add a new product:

1. Register the product keyword in `DynamicFieldDetector` if needed.
2. Add the product’s Excel column → UI `data-field` mapping in `ValidationService.buildFieldMap()` or the relevant dependent field map.
3. Make sure the coversheet dropdown mapping is known in `ProductMapper` if the product must be selected on the coversheet.

The unified scenario will automatically pick up the new product — no feature file changes needed.

**Currently supported products:** Dental, Vision, Life, Disability.

## Configuration

Configuration is loaded by Spring Boot and resolved through `ConfigReader` (a `@Component`
backed by Spring's `Environment`). Resolution order: JVM system property → OS env var →
`application-{profile}.properties` → `application.properties`.

- `src/test/resources/application.properties` — shared defaults: base URL, timeouts, **UI locators**, Case Setup toggle, logging
- `src/test/resources/application-{dev,int,qa}.properties` — per-env overrides (`app.url`, `upload.file.path`)
- Optional repo-root `.env` — loaded by `TestEnvLoader` before Spring starts; values become system properties (highest precedence)
- Feature file `Examples` table — `customerNumber`, `products`, `fileName`, `scenarioType`

Case Setup API toggle:

- `case.setup.api.enabled=true` in `application.properties` (or the active `application-{env}.properties`) enables live Case Setup approval and structure checks.
- Set it to `false` to switch to fixture-backed mode. The suite loads canned Case Setup responses from `src/test/resources/fixtures/case-setup/` instead of calling the API.
- You can also override it at runtime with `-Dcase.setup.api.enabled=false` or `CASE_SETUP_API_ENABLED=false`.
- Direct API diagnostic steps remain available when you want to exercise the Case Setup endpoints themselves.

Fixture-backed mode data points:

- When the toggle is off, the suite uses fixture data for approval, structure lookup, and coversheet UI input.
- Data supplied by the fixture instead of the live API or feature file:
    - coversheet UI values:
        - `enrollmentType`
        - `groupName`
        - `effectiveDate`
        - `departmentsRequired`
        - `division`
        - `classCode`
        - `classDescription`
    - `caseNumber`
    - `customerStatusCode`
    - `structureStatusCode`
    - `billingStatusCode`
    - `caseEffectiveDate`
    - `customerName`
    - approved `experiences` / `reports` / `subCodes` / `claimBranches` / `planStruct`
- Feature-file values that continue to drive the scenario:
    - `customerNumber`
    - `products`
    - `fileName`
    - `scenarioType`

### Validation data behavior

- Excel rows are read from `src/test/resources/testdata/{env}/` (env selected by the active profile)
- Employee SSNs are extracted dynamically from Excel for negative grouped reporting
- Uploaded file selection uses the uploaded filename, not a hardcoded first row

## Prerequisites

- Java 21+
- Maven 3.8+
- Microsoft Edge browser installed
- Network access to `https://qa.metintake.metlife.com`

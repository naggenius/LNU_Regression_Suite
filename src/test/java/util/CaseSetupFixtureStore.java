package util;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import model.CaseSetupCustomerResponse;
import model.StructureResponse;

public final class CaseSetupFixtureStore {

    private static final Path FIXTURE_DIR = Paths.get("src", "test", "resources", "fixtures", "case-setup");
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private static volatile List<CaseSetupFixtureRecord> cachedFixtures;

    private CaseSetupFixtureStore() {
    }

    public static Optional<CaseSetupCustomerResponse> findCustomerResponse(String customerNumber) {
        return findFixtureByCustomerNumber(customerNumber).map(CaseSetupFixtureRecord::getCustomer);
    }

    public static Optional<StructureResponse> findStructureResponseByCaseNumber(String caseNumber) {
        return findFixtureByCaseNumber(caseNumber).map(CaseSetupFixtureRecord::getStructure);
    }

    public static Optional<CoversheetInput> findCoversheetInputByCustomerNumber(String customerNumber) {
        return findFixtureByCustomerNumber(customerNumber).map(CaseSetupFixtureRecord::getCoversheet);
    }

    private static Optional<CaseSetupFixtureRecord> findFixtureByCustomerNumber(String customerNumber) {
        if (customerNumber == null || customerNumber.isBlank()) {
            return Optional.empty();
        }

        return loadFixtures().stream()
                .filter(record -> customerNumber.equalsIgnoreCase(record.getCustomerNumber()))
                .findFirst();
    }

    private static Optional<CaseSetupFixtureRecord> findFixtureByCaseNumber(String caseNumber) {
        if (caseNumber == null || caseNumber.isBlank()) {
            return Optional.empty();
        }

        return loadFixtures().stream()
                .filter(record -> caseNumber.equalsIgnoreCase(record.getCaseNumber())
                        || caseNumber.equalsIgnoreCase(record.getCustomerNumber())
                        || (record.getCustomer() != null
                        && caseNumber.equalsIgnoreCase(record.getCustomer().getCaseNumber())))
                .findFirst();
    }

    private static List<CaseSetupFixtureRecord> loadFixtures() {
        List<CaseSetupFixtureRecord> fixtures = cachedFixtures;
        if (fixtures != null) {
            return fixtures;
        }

        synchronized (CaseSetupFixtureStore.class) {
            if (cachedFixtures == null) {
                cachedFixtures = readFixtures();
            }
            return cachedFixtures;
        }
    }

    private static List<CaseSetupFixtureRecord> readFixtures() {
        if (!Files.exists(FIXTURE_DIR)) {
            return List.of();
        }

        try (Stream<Path> files = Files.list(FIXTURE_DIR)) {
            return files
                    .filter(Files::isRegularFile)
                    .filter(path -> path.toString().toLowerCase().endsWith(".json"))
                    .map(CaseSetupFixtureStore::readFixture)
                    .flatMap(Optional::stream)
                    .toList();
        } catch (IOException e) {
            throw new IllegalStateException("Failed to read Case Setup fixtures from " + FIXTURE_DIR, e);
        }
    }

    private static Optional<CaseSetupFixtureRecord> readFixture(Path path) {
        try {
            return Optional.of(OBJECT_MAPPER.readValue(path.toFile(), CaseSetupFixtureRecord.class));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to parse Case Setup fixture: " + path, e);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class CaseSetupFixtureRecord {
        private String customerNumber;
        private String caseNumber;
        private CoversheetInput coversheet;
        private CaseSetupCustomerResponse customer;
        private StructureResponse structure;

        public CaseSetupFixtureRecord() {
        }

        public String getCustomerNumber() {
            return customerNumber;
        }

        public void setCustomerNumber(String customerNumber) {
            this.customerNumber = customerNumber;
        }

        public String getCaseNumber() {
            return caseNumber;
        }

        public void setCaseNumber(String caseNumber) {
            this.caseNumber = caseNumber;
        }

        public CoversheetInput getCoversheet() {
            return coversheet;
        }

        public void setCoversheet(CoversheetInput coversheet) {
            this.coversheet = coversheet;
        }

        public CaseSetupCustomerResponse getCustomer() {
            return customer;
        }

        public void setCustomer(CaseSetupCustomerResponse customer) {
            this.customer = customer;
        }

        public StructureResponse getStructure() {
            return structure;
        }

        public void setStructure(StructureResponse structure) {
            this.structure = structure;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static final class CoversheetInput {
        private String enrollmentType;
        private String groupName;
        private String effectiveDate;
        private String departmentsRequired;
        private String division;
        private String classCode;
        private String classDescription;

        public CoversheetInput() {
        }

        public String getEnrollmentType() {
            return enrollmentType;
        }

        public void setEnrollmentType(String enrollmentType) {
            this.enrollmentType = enrollmentType;
        }

        public String getGroupName() {
            return groupName;
        }

        public void setGroupName(String groupName) {
            this.groupName = groupName;
        }

        public String getEffectiveDate() {
            return effectiveDate;
        }

        public void setEffectiveDate(String effectiveDate) {
            this.effectiveDate = effectiveDate;
        }

        public String getDepartmentsRequired() {
            return departmentsRequired;
        }

        public void setDepartmentsRequired(String departmentsRequired) {
            this.departmentsRequired = departmentsRequired;
        }

        public String getDivision() {
            return division;
        }

        public void setDivision(String division) {
            this.division = division;
        }

        public String getClassCode() {
            return classCode;
        }

        public void setClassCode(String classCode) {
            this.classCode = classCode;
        }

        public String getClassDescription() {
            return classDescription;
        }

        public void setClassDescription(String classDescription) {
            this.classDescription = classDescription;
        }
    }
}
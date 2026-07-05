package steps;

import org.openqa.selenium.By;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import util.BrowserHelper;
import util.ConfigReader;
import util.ExecutionContext;
import util.CaseSetupFixtureStore;
import util.CaseSetupFixtureStore.CoversheetInput;
import util.ProductMapper;
import java.util.List;

/**
 * Step definitions for login and coversheet submission.
 * Handles authentication and preparing the app for file upload.
 */
public class LoginAndCoversheetSteps {

    private static final String FALLBACK_CUSTOMER_NUMBER = "123456";

    private BrowserHelper browser() {
        return Hooks.browser();
    }

    // ======================== LOGIN ========================

    @Given("user is on login page")
    public void user_is_on_login_page() {
        log("Login page opened in Edge browser");
    }

    @When("user enters customer number {string}")
    public void user_enters_customer_number(String customerNumber) {
        ExecutionContext.setCustomerId(customerNumber);

        String inputXpath = ConfigReader.get("login.customer.input.xpath");
        String buttonXpath = ConfigReader.get("login.continue.button.xpath");

        // Enter customer number and click Continue
        browser().type(By.xpath(inputXpath), customerNumber);
        browser().click(By.xpath(buttonXpath));

        log("Customer ID entered and Continue clicked: " + customerNumber);
    }

    @Then("user should be logged in successfully")
    public void user_should_be_logged_in_successfully() {
        // Verify coversheet page loads after login
        browser().waitForVisible(By.xpath(ConfigReader.get("coversheet.header")));
        log("User logged in — Coversheet page displayed");
    }

    // ======================== COVERSHEET ========================

    @When("user fills and submits the coversheet with products {string}")
    public void user_fills_and_submits_the_coversheet_with_products(String productsString) {
        // Parse comma-separated products from feature file
        List<String> requestedProducts = ProductMapper.parseProductsFromString(productsString);
        ExecutionContext.setSelectedProducts(requestedProducts);
        
        BrowserHelper helper = browser();
        By uploadBtnLocator = By.id("uploadEnrollmentFileButton");
        String customerNumber = ExecutionContext.getCustomerId();

        if (customerNumber == null || customerNumber.isBlank()) {
            throw new IllegalStateException("Customer number must be set before filling the coversheet");
        }

        CoversheetInput coversheet = CaseSetupFixtureStore.findCoversheetInputByCustomerNumber(customerNumber)
                .or(() -> CaseSetupFixtureStore.findCoversheetInputByCustomerNumber(FALLBACK_CUSTOMER_NUMBER))
                .orElseThrow(() -> new IllegalStateException(
                        "No coversheet fixture found for customerNumber=" + customerNumber));

        // Skip if already submitted
        if (isUploadAlreadyEnabled(uploadBtnLocator)) {
            log("Coversheet already submitted — upload enabled");
            return;
        }

        // Fill required form fields
        fillRequiredFields(
                helper,
                coversheet.getEnrollmentType(),
                coversheet.getGroupName(),
                coversheet.getEffectiveDate(),
                coversheet.getDepartmentsRequired()
        );

        // Add core class and multiple products
        addCoreClassIfNeeded(
                helper,
                coversheet.getDivision(),
                coversheet.getClassCode(),
                coversheet.getClassDescription(),
                requestedProducts
        );

        // Handle optional conditional radio sections
        handleConditionalRadios(helper);

        // Submit the coversheet
        helper.jsClick(By.id("submitCompletedCoversheetButton"));

        // Confirm upload button becomes enabled
        helper.waitForAttribute(uploadBtnLocator, "data-upload-enabled", "true");
        log("Coversheet submitted — upload button enabled. Products selected: " + requestedProducts);
    }

    @When("user fills and submits the coversheet")
    public void user_fills_and_submits_the_coversheet() {
        // Default backward compatibility: use single product from fixture
        user_fills_and_submits_the_coversheet_with_products("Dental");
    }

    // ======================== PRIVATE HELPERS ========================

    private boolean isUploadAlreadyEnabled(By uploadBtnLocator) {
        try {
            return "true".equals(browser().getAttribute(uploadBtnLocator, "data-upload-enabled"));
        } catch (Exception e) {
            return false;
        }
    }

    private void fillRequiredFields(BrowserHelper b, String enrollType, String grpName, String effDate, String deptRequired) {
        b.selectByValue(By.id("enrollmentType"), enrollType);
        b.type(By.id("groupName"), grpName);
        b.type(By.id("effectiveDate"), effDate);
        b.selectRadio("departmentsRequired", deptRequired);
    }

    private void addCoreClassIfNeeded(BrowserHelper b, String division, String classCode, String classDescription, List<String> productsToAdd) {
        By classRowLocator = By.cssSelector(".coversheet-coreclasses .classes-table-section__table-row");

        if (b.hasElements(classRowLocator)) {
            return; // Class already exists
        }

        // Open Add Class modal
        b.click(By.id("add-class-button"));
        b.waitForVisible(By.cssSelector(".add-class-modal__content"));

        // Fill class details using BrowserHelper
        b.type(By.id("class-division"), division);
        b.type(By.id("class-class"), classCode);
        b.type(By.id("class-description"), classDescription);

        // Get available products from fixture
        String customerNumber = ExecutionContext.getCustomerId();
        List<String> availableProducts = ProductMapper.getAvailableProductsFromFixture(customerNumber);
        
        log("Available products from fixture: " + availableProducts);
        log("Adding products: " + productsToAdd);

        // Add coverage rows for each requested product
        int rowIndex = 0;
        for (String productName : productsToAdd) {
            // Click "Add Coverage" button
            b.click(By.cssSelector("[data-action*='addCoverage']"));
            
            // Wait for coverage select to appear
            String selectSelector = rowIndex == 0 
                ? ".add-class-form__coverage-table tbody select"
                : ".add-class-form__coverage-table tbody select:nth-of-type(" + (rowIndex + 1) + ")";
            b.waitForPresent(By.cssSelector(selectSelector));
            
            // Get the dropdown index for this product
            int dropdownIndex = ProductMapper.getDropdownIndex(productName, availableProducts);
            log("Selecting product " + (rowIndex + 1) + ": " + productName + " at index " + dropdownIndex);
            
            // Select the product by index
            b.selectByIndex(By.cssSelector(selectSelector), dropdownIndex);
            
            rowIndex++;
        }

        // Save and wait for modal to close
        b.jsClick(By.cssSelector(".add-class-form__button--primary"));
        b.waitForInvisible(By.cssSelector(".add-class-modal__content"));
        
        log("Class created with " + productsToAdd.size() + " product(s)");
    }

    private void addCoreClassIfNeeded(BrowserHelper b, String division, String classCode, String classDescription) {
        addCoreClassIfNeeded(b, division, classCode, classDescription, List.of("Dental"));
    }

    private void handleConditionalRadios(BrowserHelper b) {
        // Select "No" for salary enrollment if section is visible and unselected
        selectRadioIfVisibleAndUnselected(b, "enrollSalariesSection", "enrollSalaries", "no");
        // Select "No" for dental benefit waiting if section is visible and unselected
        selectRadioIfVisibleAndUnselected(b, "dentalBenefitWaitingSection", "dentalBenefitWaiting", "no");
    }

    private void selectRadioIfVisibleAndUnselected(BrowserHelper b, String sectionId, String radioName, String value) {
        try {
            if (b.isDisplayed(By.id(sectionId))) {
                var radios = b.getDriver().findElements(By.cssSelector("input[name='" + radioName + "']"));
                boolean anySelected = radios.stream().anyMatch(r -> r.isSelected());
                if (!anySelected) {
                    b.selectRadio(radioName, value);
                }
            }
        } catch (Exception ignored) {
        }
    }

    private void log(String msg) {
        System.out.println("[LOGIN/COVERSHEET] " + msg);
    }
}

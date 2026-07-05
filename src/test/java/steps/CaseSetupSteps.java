package steps;

import io.cucumber.java.en.Given;
import util.CaseSetupApiClient;
import org.junit.Assert;
import model.CaseSetupCustomerResponse;

public class CaseSetupSteps {

    private final CaseSetupApiClient client = new CaseSetupApiClient();

    @Given("Case Setup customer {string} is approved")
    public void case_setup_customer_is_approved(String customerNumber) {
        if (client.isFixtureModeEnabled()) {
            System.out.println("Case Setup fixture-backed mode enabled - loading approval fixture for customerNumber=" + customerNumber);
        }

        CaseSetupCustomerResponse customerResponse = loadCustomerPojo(customerNumber);

        if (customerResponse == null) {
            Assert.fail("Case Setup data unavailable for customer approval check");
        }

        Assert.assertNotNull("No response from Case Setup", customerResponse);
        String ccode = customerResponse.getCustomerStatusCode();
        String scode = customerResponse.getStructureStatusCode();
        String bcode = customerResponse.getBillingStatusCode();
        if (!"A".equals(ccode) || !"A".equals(scode) || !"A".equals(bcode)) {
            Assert.fail("Customer not approved in Case Setup (CUSTOMER_NOT_APPROVED)");
        }
    }

    private CaseSetupCustomerResponse loadCustomerPojo(String customerNumber) {
        return client.getCustomerPojo(customerNumber);
    }
}

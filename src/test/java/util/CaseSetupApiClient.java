package util;

import io.restassured.RestAssured;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import model.CaseSetupCustomerResponse;
import model.StructureResponse;

import java.util.Optional;

public class CaseSetupApiClient {

    private static final String DEFAULT_BASE_URL = "http://localhost:8080";
    private static final String FALLBACK_CUSTOMER_NUMBER = "123456";

    private static final String PROP_BASE_URL = "case.setup.baseUrl";
    private static final String ENV_BASE_URL = "CASE_SETUP_API_BASE_URL";

    private final String baseUrl;

    public CaseSetupApiClient() {
        this.baseUrl = resolveValue(PROP_BASE_URL, ENV_BASE_URL)
                .orElse(DEFAULT_BASE_URL);
    }

    // ================= PUBLIC API =================

    public boolean isFixtureModeEnabled() {
        return !isCaseSetupApiEnabled();
    }

    public CaseSetupCustomerResponse getCustomerPojo(String customerNumber) {
        return fetchWithFallback(
                () -> getPojo("/customer/customer", "customerNumber", customerNumber, CaseSetupCustomerResponse.class),
                () -> CaseSetupFixtureStore.findCustomerResponse(customerNumber)
                        .or(() -> CaseSetupFixtureStore.findCustomerResponse(FALLBACK_CUSTOMER_NUMBER))
                        .orElseThrow(() -> new IllegalStateException(
                                "No Case Setup customer fixture found for fallback=" + FALLBACK_CUSTOMER_NUMBER)),
                "customerNumber=" + customerNumber
        );
    }


    private <T> T fetchWithFallback(SupplierWithException<T> liveCall,
                                   SupplierWithException<T> fallback,
                                   String identifier) {

        if (isFixtureModeEnabled()) {
            return fallback.get();
        }

        try {
            T response = liveCall.get();
            if (response != null) {
                return response;
            }
            log("Live lookup returned no payload for " + identifier + ", using fallback");
        } catch (Exception ex) {
            log("Live lookup failed for " + identifier + ", using fallback: " + ex.getMessage());
        }

        return fallback.get();
    }

    private <T> T getPojo(String path, String queryName, String queryValue, Class<T> responseType) {
        Response response = execute(path, queryName, queryValue);
        return response.getStatusCode() == 200 ? response.as(responseType) : null;
    }

    private Response execute(String path, String queryName, String queryValue) {
        return buildRequest()
                .queryParam(queryName, queryValue)
                .when()
                .get(baseUrl + path);
    }

    private RequestSpecification buildRequest() {
        RestAssured.useRelaxedHTTPSValidation();

        return RestAssured.given()
                .header("Accept", "application/json")
                .header("loginid", normalize(headerLoginId()))
                .header("metrolename", normalize(headerMetrolename()));
    }

    // ================= CONFIG HELPERS =================

    private Optional<String> resolveValue(String propertyKey, String envKey) {
        return Optional.ofNullable(System.getProperty(propertyKey))
                .or(() -> Optional.ofNullable(System.getProperty(envKey)))
                .or(() -> Optional.ofNullable(ConfigReader.get(propertyKey)))
                .or(() -> Optional.ofNullable(System.getenv(envKey)));
    }

    private String headerLoginId() {
        return resolveValue("case.setup.loginId", "CASE_SETUP_API_LOGIN_ID").orElse(null);
    }

    private String headerMetrolename() {
        return resolveValue("case.setup.metrolename", "CASE_SETUP_API_METROLE_NAME").orElse(null);
    }

    private boolean isCaseSetupApiEnabled() {
        return resolveValue("case.setup.api.enabled", "CASE_SETUP_API_ENABLED")
                .map(v -> Boolean.parseBoolean(v.trim()))
                .orElse(true);
    }

    private String normalize(String value) {
        return value == null ? "" : value;
    }

    private void log(String message) {
        System.out.println("[CASE-SETUP] " + message);
    }

    // ================= FUNCTIONAL INTERFACE =================

    @FunctionalInterface
    private interface SupplierWithException<T> {
        T get();
    }
}
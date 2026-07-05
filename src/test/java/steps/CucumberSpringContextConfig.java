package steps;

import config.TestApplication;
import hooks.TestEnvLoader;
import io.cucumber.spring.CucumberContextConfiguration;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Wires the Cucumber test context into Spring Boot.
 *
 * Must be in the Cucumber glue path ("steps") so Cucumber picks it up.
 * The static initializer loads the .env file BEFORE Spring reads its
 * PropertySources, so env-file values are visible as system properties.
 */
@CucumberContextConfiguration
@SpringBootTest(
    classes = TestApplication.class,
    webEnvironment = SpringBootTest.WebEnvironment.NONE
)
public class CucumberSpringContextConfig {

    static {
        // Load .env file as system properties before Spring context initializes.
        // Spring's Environment will then pick them up automatically.
        TestEnvLoader.loadEnv();
    }
}

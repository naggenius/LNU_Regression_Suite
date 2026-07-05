package config;

import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Minimal Spring Boot application class for the regression test suite.
 * Only scans the "util" package for @Component beans (e.g. ConfigReader).
 * Step definitions are managed by Cucumber, not Spring's component scan.
 */
@SpringBootApplication(scanBasePackages = "util")
public class TestApplication {
}


package hooks;

import io.cucumber.java.BeforeAll;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.Properties;

public class TestEnvLoader {

    private static final String DEFAULT_ENV = ".env";
    private static final String FALLBACK_ENV = "regression_suite/.env";

    @BeforeAll
    public static void loadEnv() {
        Path envPath = resolveEnvFile();
        if (envPath == null) {
            return; // env file is optional
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(envPath)) {
            properties.load(input);
            setSystemProperties(properties);
        } catch (IOException e) {
            // Optionally log if needed
            // e.g., Logger.warn("Failed to load env file: " + envPath, e);
        }
    }

    private static Path resolveEnvFile() {
        Path defaultPath = Paths.get(DEFAULT_ENV);
        if (Files.exists(defaultPath)) {
            return defaultPath;
        }

        Path fallbackPath = Paths.get(FALLBACK_ENV);
        return Files.exists(fallbackPath) ? fallbackPath : null;
    }

    private static void setSystemProperties(Properties properties) {
        properties.forEach((key, value) -> {
            String name = key.toString();
            String val = value.toString();

            if (System.getProperty(name) == null) {
                System.setProperty(name, val);
            }
        });
    }
}

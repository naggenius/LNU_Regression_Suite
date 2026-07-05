package util;

import org.springframework.context.EnvironmentAware;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

/**
 * Central config accessor backed by Spring's Environment.
 *
 * Resolution order (handled automatically by Spring):
 *   1. JVM system property   (-Dapp.url=...)
 *   2. OS environment var    (APP_URL=...)
 *   3. application-{profile}.properties
 *   4. application.properties
 *
 * Spring is injected via EnvironmentAware into the static holder so that
 * existing static ConfigReader.get() call sites require no changes.
 */
@Component
public class ConfigReader implements EnvironmentAware {

    private static Environment environment;

    @Override
    public void setEnvironment(Environment env) {
        ConfigReader.environment = env;
    }

    public static String get(String key) {
        if (environment != null) {
            return environment.getProperty(key);
        }
        return null;
    }

    /**
     * No-op: Spring Boot auto-loads application.properties and profile variants.
     * Retained for backward compatibility with any call sites.
     */
    public static void load(String fileName) {
        // No-op — properties are loaded by Spring's Environment.
    }
}

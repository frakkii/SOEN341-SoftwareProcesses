package com.example.demo.config;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

// CSRF protection is off in SecurityConfig (static analysis finding SA-01). What protects the
// session instead is the cookie: SameSite=Lax keeps browsers from sending it with requests that
// other sites start (form posts, fetch), and HttpOnly keeps page scripts from reading it. Tests
// use their own application.properties, so this reads the app's real one to make sure those two
// settings are never dropped.
class SessionCookieConfigTest {

    private static Properties appProperties() throws IOException {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(
                Path.of("src/main/resources/application.properties"), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    @Test
    void sessionCookieIsSameSiteLaxAndHttpOnly() throws IOException {
        Properties properties = appProperties();

        assertThat(properties.getProperty("server.servlet.session.cookie.same-site")).isEqualToIgnoringCase("lax");
        assertThat(properties.getProperty("server.servlet.session.cookie.http-only")).isEqualTo("true");
    }
}

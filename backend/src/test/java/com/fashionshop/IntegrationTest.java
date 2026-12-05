package com.fashionshop;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;

/**
 * The whole application on a random port against a real PostgreSQL. Every IT uses exactly this, so Spring
 * builds one context and one container for the whole run (lesson G5.03 5.4: a different configuration per
 * test class means a new context and a new database each time).
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
@TestPropertySource(
        properties = {
            "shop.security.dev-admin.username=" + IntegrationTest.ADMIN_USER,
            "shop.security.dev-admin.password=" + IntegrationTest.ADMIN_PASSWORD,
            "shop.security.dev-staff.username=" + IntegrationTest.STAFF_USER,
            "shop.security.dev-staff.password=" + IntegrationTest.STAFF_PASSWORD
        })
public @interface IntegrationTest {

    String ADMIN_USER = "it-admin";
    String ADMIN_PASSWORD = "it-admin-password";
    String STAFF_USER = "it-staff";
    String STAFF_PASSWORD = "it-staff-password";
}

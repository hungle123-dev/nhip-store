package com.fashionshop.shared.security;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * One back-office account for local development until the identity module exists (milestone M3).
 * Set only in the {@code local} profile; with no username nobody can sign in to the admin API.
 */
@ConfigurationProperties("shop.security.dev-admin")
record DevAdminProperties(
        @Nullable String username, @Nullable String password) {

    boolean isConfigured() {
        return username != null && !username.isBlank() && password != null && !password.isBlank();
    }
}

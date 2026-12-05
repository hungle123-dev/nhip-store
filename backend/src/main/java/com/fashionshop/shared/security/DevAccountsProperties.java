package com.fashionshop.shared.security;

import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Back-office accounts for local development until the identity module exists (milestone M3): one ADMIN
 * ({@code shop.security.dev-admin}) and one STAFF ({@code shop.security.dev-staff}), so both sides of BR-54
 * can be tried by hand. Set only in the {@code local} profile; an account with no username does not exist.
 */
@ConfigurationProperties("shop.security")
record DevAccountsProperties(
        @Nullable DevAccount devAdmin, @Nullable DevAccount devStaff) {

    /** The accounts that are fully configured, each with the one role it stands for. */
    List<SignIn> signIns() {
        var signIns = new ArrayList<SignIn>(2);
        add(signIns, Roles.ADMIN, devAdmin);
        add(signIns, Roles.STAFF, devStaff);
        return List.copyOf(signIns);
    }

    private static void add(List<SignIn> signIns, String role, @Nullable DevAccount account) {
        if (account == null) {
            return;
        }
        String username = account.username();
        String password = account.password();
        if (username != null && !username.isBlank() && password != null && !password.isBlank()) {
            signIns.add(new SignIn(username, password, role));
        }
    }

    record DevAccount(@Nullable String username, @Nullable String password) {}

    record SignIn(String username, String password, String role) {}
}

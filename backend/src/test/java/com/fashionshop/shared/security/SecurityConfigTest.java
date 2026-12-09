package com.fashionshop.shared.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.fashionshop.shared.web.Problems;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = SecurityConfigTest.ProbeController.class)
@Import({SecurityConfig.class, SecurityConfigTest.ProbeController.class})
@TestPropertySource(
        properties = {"shop.security.dev-admin.username=admin", "shop.security.dev-admin.password=secret-pass"})
class SecurityConfigTest {

    @Autowired
    MockMvcTester mvc;

    @Test
    void publicApiNeedsNoLogin() {
        assertThat(mvc.get().uri("/api/v1/probe")).hasStatusOk();
    }

    @Test
    void adminApiWithoutCredentialsIsAProblemDetails401() {
        var result = mvc.get().uri("/api/v1/admin/probe").exchange();

        assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED);
        assertThat(result).hasContentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("UNAUTHENTICATED");
    }

    @Test
    void devAdminSignsInWithHttpBasic() {
        var result = mvc.get()
                .uri("/api/v1/admin/probe")
                .header("Authorization", "Basic YWRtaW46c2VjcmV0LXBhc3M=") // admin:secret-pass
                .exchange();

        assertThat(result).hasStatusOk();
    }

    @Test
    void wrongPasswordIsRejected() {
        var result = mvc.get()
                .uri("/api/v1/admin/probe")
                .header("Authorization", "Basic YWRtaW46d3Jvbmc=") // admin:wrong
                .exchange();

        assertThat(result).hasStatus(HttpStatus.UNAUTHORIZED);
    }

    @Test
    @WithMockUser(roles = Roles.CUSTOMER)
    void customerCannotUseTheAdminApi() {
        var result = mvc.get().uri("/api/v1/admin/probe").exchange();

        assertThat(result).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(result).bodyJson().extractingPath("$.code").isEqualTo("FORBIDDEN");
        // A refusal by URL rule and one by @PreAuthorize must look the same to the client.
        assertThat(result).bodyJson().extractingPath("$.type").isEqualTo("https://nhip.example/problems/forbidden");
        assertThat(result).bodyJson().extractingPath("$.detail").isEqualTo(Problems.FORBIDDEN_DETAIL);
    }

    @Test
    @WithMockUser(roles = Roles.STAFF)
    void staffIsBackOffice() {
        assertThat(mvc.get().uri("/api/v1/admin/probe")).hasStatusOk();
    }

    @RestController
    static class ProbeController {

        @GetMapping("/api/v1/probe")
        String publicProbe() {
            return "ok";
        }

        @GetMapping("/api/v1/admin/probe")
        @PreAuthorize(Permissions.CATALOG_READ)
        String adminProbe() {
            return "ok";
        }
    }
}

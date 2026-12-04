package com.fashionshop;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

/**
 * Only health and info are public; nothing that can leak configuration or memory is exposed
 * (lesson G4.03 11 and 14.2 #7). Same context configuration as ApiContractTest, so Spring reuses it.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ActuatorExposureTest {

    private final RestClient http;

    ActuatorExposureTest(@Value("${local.server.port}") int port) {
        this.http = RestClient.builder()
                .baseUrl("http://localhost:" + port)
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {})
                .build();
    }

    @Test
    void healthIsPublicAndUp() {
        var body = http.get().uri("/actuator/health").retrieve().body(String.class);

        assertThat(body).contains("\"status\":\"UP\"");
    }

    @Test
    void sensitiveEndpointsAreNotExposed() {
        for (var path : new String[] {"/actuator/env", "/actuator/heapdump", "/actuator/configprops"}) {
            var status = http.get().uri(path).retrieve().toBodilessEntity().getStatusCode();
            assertThat(status.value()).as(path).isIn(401, 404);
        }
    }

    @Test
    void moduleStructureNeedsAdmin() {
        var status = http.get()
                .uri("/actuator/modulith")
                .retrieve()
                .toBodilessEntity()
                .getStatusCode();

        assertThat(status.value()).isEqualTo(401);
    }
}

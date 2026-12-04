package com.fashionshop;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Boots the whole application against a real database and guards the published API contract
 * (docs/engineering/coding-conventions.md 3.1). Regenerate with {@code -Dcontracts.write=true}
 * after an intended change; CI compares the committed file against the base branch with oasdiff.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class ApiContractTest {

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final RestClient http;

    ApiContractTest(@Value("${local.server.port}") int port) {
        this.http = RestClient.create("http://localhost:" + port);
    }

    @Test
    void metaEndpointAnswers() {
        var body = http.get().uri("/api/v1/meta").retrieve().body(String.class);

        var meta = JSON.readTree(body);
        assertThat(meta.path("name").asString()).isEqualTo("fashion-shop");
        assertThat(meta.path("apiVersion").asString()).isEqualTo("v1");
    }

    @Test
    void openApiContractIsUpToDate() throws IOException {
        var actual = JSON.readTree(http.get().uri("/v3/api-docs").retrieve().body(String.class));
        var contract = Path.of(System.getProperty("contracts.dir", "../contracts"), "openapi.json");

        if (Boolean.getBoolean("contracts.write")) {
            Files.createDirectories(contract.getParent());
            Files.writeString(contract, JSON.writerWithDefaultPrettyPrinter().writeValueAsString(actual) + "\n");
        }

        JsonNode committed = JSON.readTree(Files.readString(contract));
        assertThat(actual)
                .as(
                        "API changed: run `task contracts` (mvnw test -Dcontracts.write=true) and commit contracts/openapi.json")
                .isEqualTo(committed);
    }
}

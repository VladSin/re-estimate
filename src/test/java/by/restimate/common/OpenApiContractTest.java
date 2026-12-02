package by.restimate.common;

import by.restimate.support.IntegrationTestBase;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Locks the public API contract: the project must expose exactly 27 business
 * operations, and bearer security must be applied per operation rather than
 * globally so that auth and active legal documents stay public.
 */
class OpenApiContractTest extends IntegrationTestBase {

    private static final Set<String> HTTP_METHODS = Set.of("get", "post", "put", "patch", "delete");

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void apiExposesExactlyTwentySevenOperationsWithExplicitSecurity() throws Exception {
        String body = mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode document = objectMapper.readTree(body);

        Set<String> operations = new TreeSet<>();
        document.get("paths").properties().forEach(path ->
                path.getValue().properties().forEach(method -> {
                    if (HTTP_METHODS.contains(method.getKey())) {
                        operations.add(method.getKey().toUpperCase() + " " + path.getKey());
                    }
                }));

        assertThat(operations).hasSize(27);
        assertThat(document.has("security")).isFalse();

        assertThat(operations).contains(
                "GET /api/v1/me",
                "POST /api/v1/auth/password-reset/request",
                "POST /api/v1/auth/password-reset/confirm",
                "GET /api/v1/projects/{projectId}/works",
                "GET /api/v1/projects/{projectId}/budget",
                "PATCH /api/v1/projects/{id}",
                "GET /api/v1/projects/{projectId}/expenses/{expenseId}",
                "POST /api/v1/projects/{projectId}/expenses/{expenseId}/allocations",
                "GET /api/v1/projects/{projectId}/receipts/{receiptId}/file",
                "DELETE /api/v1/projects/{projectId}/receipts/{receiptId}",
                "POST /api/v1/projects/{projectId}/receipts/{receiptId}/confirm",
                "GET /api/v1/documents/active",
                "POST /api/v1/consents",
                "GET /api/v1/projects/{projectId}/estimate");

        assertThat(securityOf(document, "get", "/api/v1/documents/active")).isNull();
        assertThat(securityOf(document, "post", "/api/v1/auth/login")).isNull();
        assertThat(securityOf(document, "post", "/api/v1/auth/refresh")).isNull();
        assertThat(securityOf(document, "get", "/api/v1/me")).isNotNull();
        assertThat(securityOf(document, "get", "/api/v1/projects")).isNotNull();
        assertThat(securityOf(document, "get", "/api/v1/projects/{projectId}/receipts/{receiptId}/file"))
                .isNotNull();
    }

    private JsonNode securityOf(JsonNode document, String method, String path) {
        return document.get("paths").get(path).get(method).get("security");
    }
}

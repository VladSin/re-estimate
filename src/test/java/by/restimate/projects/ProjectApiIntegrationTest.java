package by.restimate.projects;

import by.restimate.documents.domain.LegalDocument;
import by.restimate.documents.infrastructure.LegalDocumentRepository;
import by.restimate.support.ApiTestSupport;
import by.restimate.works.domain.Work;
import by.restimate.works.infrastructure.WorkRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ProjectApiIntegrationTest extends ApiTestSupport {

    private static final String PASSWORD = "correct-horse-battery";

    @Autowired
    private WorkRepository works;
    @Autowired
    private LegalDocumentRepository legalDocuments;

    private String accessToken;
    private String email;

    @BeforeEach
    void setUp() throws Exception {
        email = uniqueEmail();
        accessToken = registerAndVerifyAndLogin(email, PASSWORD);
    }

    @Test
    void projectLifecycleAndOwnerIsolation() throws Exception {
        UUID projectId = createProject("Renovation");

        mockMvc.perform(get("/api/v1/projects").header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].id").value(projectId.toString()))
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(get("/api/v1/projects/{id}", projectId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renovation"))
                .andExpect(jsonPath("$.ownerUserId").doesNotExist());

        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Renovation 2027", "status", "ARCHIVED",
                                "budgetAmount", 5000))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Renovation 2027"))
                .andExpect(jsonPath("$.status").value("ARCHIVED"));

        String otherToken = registerAndVerifyAndLogin(uniqueEmail(), PASSWORD);
        mockMvc.perform(get("/api/v1/projects/{id}", projectId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .header("Authorization", "Bearer " + otherToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", "Stolen"))))
                .andExpect(status().isNotFound());
    }

    @Test
    void projectValidationUsesStableErrorFormat() throws Exception {
        mockMvc.perform(post("/api/v1/projects")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", " "))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fields.name").exists());

        UUID projectId = createProject("Valid");
        mockMvc.perform(patch("/api/v1/projects/{id}", projectId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void expenseWorkflowValidationAllocationsAndBudget() throws Exception {
        UUID projectId = createProject("Expense project");
        Work work = new Work();
        work.setProjectId(projectId);
        work.setName("Tiling");
        work.setStatus("PLANNED");
        work.setPlannedAmount(new BigDecimal("500.00"));
        work = works.save(work);

        mockMvc.perform(get("/api/v1/projects/{projectId}/works", projectId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(work.getId().toString()));

        // Null type must be a 400 validation error, never a 500 NPE.
        mockMvc.perform(post("/api/v1/projects/{projectId}/expenses", projectId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("title", "Tiles", "amount", 100))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.type").exists());

        mockMvc.perform(post("/api/v1/projects/{projectId}/expenses", projectId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("type", "INVALID", "title", "Tiles", "amount", 100))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));

        mockMvc.perform(post("/api/v1/projects/{projectId}/expenses", projectId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("type", "MATERIAL", "title", "Tiles", "amount", 100,
                                "currency", "USD"))))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("UNPROCESSABLE_ENTITY"));

        MvcResult created = mockMvc.perform(post("/api/v1/projects/{projectId}/expenses", projectId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("type", "MATERIAL", "title", " Tiles ", "amount", 100,
                                "workId", work.getId().toString(), "comment", "first"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currency").value("BYN"))
                .andReturn();
        UUID expenseId = UUID.fromString(parse(created).get("id").asText());

        mockMvc.perform(get("/api/v1/projects/{projectId}/expenses", projectId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(expenseId.toString()));

        mockMvc.perform(get("/api/v1/projects/{projectId}/expenses/{expenseId}", projectId, expenseId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Tiles"));

        Work secondWork = new Work();
        secondWork.setProjectId(projectId);
        secondWork.setName("Painting");
        secondWork.setStatus("PLANNED");
        secondWork = works.save(secondWork);

        mockMvc.perform(post("/api/v1/projects/{projectId}/expenses/{expenseId}/allocations", projectId, expenseId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("workId", work.getId().toString(), "amount", 60))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.allocatedTotal").value(60.0));

        mockMvc.perform(post("/api/v1/projects/{projectId}/expenses/{expenseId}/allocations", projectId, expenseId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("workId", work.getId().toString(), "amount", 10))))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/v1/projects/{projectId}/expenses/{expenseId}/allocations", projectId, expenseId)
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("workId", secondWork.getId().toString(), "amount", 50))))
                .andExpect(status().isUnprocessableEntity());

        MvcResult budget = mockMvc.perform(get("/api/v1/projects/{projectId}/budget", projectId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode budgetBody = parse(budget);
        assertThat(budgetBody.get("spentAmount").decimalValue()).isEqualByComparingTo("100.00");
        assertThat(budgetBody.get("expenseCount").asLong()).isEqualTo(1);
        assertThat(budgetBody.get("spentByType").get("MATERIAL").decimalValue())
                .isEqualByComparingTo("100.00");

        mockMvc.perform(get("/api/v1/projects/{projectId}/estimate", projectId)
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.items").isEmpty());

        String otherToken = registerAndVerifyAndLogin(uniqueEmail(), PASSWORD);
        mockMvc.perform(get("/api/v1/projects/{projectId}/expenses/{expenseId}", projectId, expenseId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void activeDocumentsArePublicAndConsentIsRecorded() throws Exception {
        LegalDocument document = new LegalDocument();
        document.setDocumentType("TERMS_OF_SERVICE");
        document.setVersion("2026-12");
        document.setContentSha256("a".repeat(64));
        document.setActive(true);
        document.setPublishedAt(Instant.now());
        document = legalDocuments.save(document);

        mockMvc.perform(get("/api/v1/documents/active").param("type", "TERMS_OF_SERVICE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(document.getId().toString()))
                .andExpect(jsonPath("$[0].version").value("2026-12"));

        mockMvc.perform(post("/api/v1/consents")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("legalDocumentId", document.getId().toString(),
                                "consentType", "PERSONAL_DATA_PROCESSING", "granted", true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.granted").value(true))
                .andExpect(jsonPath("$.legalDocumentId").value(document.getId().toString()));

        mockMvc.perform(post("/api/v1/consents")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("legalDocumentId", document.getId().toString(),
                                "consentType", "PERSONAL_DATA_PROCESSING", "granted", true))))
                .andExpect(status().isUnauthorized());
    }

    private UUID createProject(String name) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/projects")
                        .header("Authorization", "Bearer " + accessToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name, "budgetAmount", 1000))))
                .andExpect(status().isCreated())
                .andReturn();
        return UUID.fromString(parse(result).get("id").asText());
    }
}

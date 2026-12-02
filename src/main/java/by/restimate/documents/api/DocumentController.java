package by.restimate.documents.api;

import by.restimate.common.api.ApiError;
import by.restimate.documents.api.dto.LegalDocumentResponse;
import by.restimate.documents.application.DocumentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@Tag(name = "Legal documents", description = "Public active legal document versions")
public class DocumentController {

    private final DocumentService service;

    @GetMapping("/active")
    @Operation(summary = "List active legal documents",
            description = "Public endpoint. Optionally filter by document type, for example TERMS_OF_SERVICE.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Active documents",
                    content = @Content(array = @ArraySchema(schema = @Schema(implementation = LegalDocumentResponse.class)))),
            @ApiResponse(responseCode = "400", description = "Invalid document type",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public List<LegalDocumentResponse> active(
            @Parameter(description = "Optional document type filter")
            @RequestParam(required = false) String type) {
        return service.listActive(type);
    }
}

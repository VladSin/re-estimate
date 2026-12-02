package by.restimate.receipts.api;

import by.restimate.common.api.ApiError;
import by.restimate.common.api.PageResponse;
import by.restimate.common.security.AuthenticatedUser;
import by.restimate.expenses.api.dto.ExpenseResponse;
import by.restimate.receipts.api.dto.ConfirmReceiptRequest;
import by.restimate.receipts.api.dto.ReceiptResponse;
import by.restimate.receipts.application.ReceiptDownload;
import by.restimate.receipts.application.ReceiptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/receipts")
@RequiredArgsConstructor
@Tag(name = "Receipts", description = "Private receipt upload, download, confirmation and lifecycle")
@SecurityRequirement(name = "bearerAuth")
public class ReceiptController {

    private final ReceiptService service;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Upload a receipt",
            description = "Accepts JPEG, PNG, WebP or PDF up to 10 MB. The declared content type and the file signature must match.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Receipt stored",
                    content = @Content(schema = @Schema(implementation = ReceiptResponse.class))),
            @ApiResponse(responseCode = "400", description = "Empty file, unsupported type or signature mismatch",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Project not found",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "413", description = "File exceeds the upload limit",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ReceiptResponse upload(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId,
                                  @Parameter(description = "Receipt image or PDF", required = true)
                                  @RequestPart("file") MultipartFile file) {
        return service.upload(AuthenticatedUser.id(jwt), projectId, file);
    }

    @GetMapping
    @Operation(summary = "List receipts of an owned project")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Page of receipts"),
            @ApiResponse(responseCode = "400", description = "Invalid pagination parameters",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Project not found",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public PageResponse<ReceiptResponse> list(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID projectId,
            @Parameter(description = "Zero-based page index") @RequestParam(defaultValue = "0") @Min(0) int page,
            @Parameter(description = "Page size, at most 100") @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(AuthenticatedUser.id(jwt), projectId, page, size);
    }

    @GetMapping("/{receiptId}/file")
    @Operation(summary = "Download the private receipt file",
            description = "The response is always an attachment and is never cached as a public URL.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Receipt file",
                    content = @Content(mediaType = MediaType.APPLICATION_OCTET_STREAM_VALUE)),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Receipt not found",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<InputStreamResource> download(@AuthenticationPrincipal Jwt jwt,
                                                        @PathVariable UUID projectId,
                                                        @PathVariable UUID receiptId) {
        ReceiptDownload download = service.download(AuthenticatedUser.id(jwt), projectId, receiptId);
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename(download.filename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .contentLength(download.size())
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(new InputStreamResource(download.content()));
    }

    @DeleteMapping("/{receiptId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an unconfirmed receipt",
            description = "Confirmed receipts linked to an expense are protected from deletion.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Receipt deleted"),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Receipt not found",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Receipt is confirmed",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public void delete(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId,
                       @PathVariable UUID receiptId) {
        service.delete(AuthenticatedUser.id(jwt), projectId, receiptId);
    }

    @PostMapping("/{receiptId}/confirm")
    @Operation(summary = "Confirm a receipt and create an expense",
            description = "Creates exactly one expense from the receipt total in the same transaction. "
                    + "Repeated confirmation returns the already linked expense (idempotent).")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Expense linked to the receipt",
                    content = @Content(schema = @Schema(implementation = ExpenseResponse.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Receipt not found",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "409", description = "Inconsistent confirmed state",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "422", description = "Receipt has no positive total amount",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ExpenseResponse confirm(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId,
                                   @PathVariable UUID receiptId,
                                   @Valid @RequestBody(required = false) ConfirmReceiptRequest request) {
        return service.confirm(AuthenticatedUser.id(jwt), projectId, receiptId, request);
    }
}

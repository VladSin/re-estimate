package by.restimate.documents.api;

import by.restimate.common.api.ApiError;
import by.restimate.common.security.AuthenticatedUser;
import by.restimate.documents.api.dto.ConsentRequest;
import by.restimate.documents.api.dto.ConsentResponse;
import by.restimate.documents.application.ConsentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/consents")
@RequiredArgsConstructor
@Tag(name = "Consents", description = "Evidence of user consent decisions")
@SecurityRequirement(name = "bearerAuth")
public class ConsentController {

    private final ConsentService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Record a consent decision",
            description = "Stores the document version, purpose, decision and a hashed client address for audit evidence.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Consent recorded",
                    content = @Content(schema = @Schema(implementation = ConsentResponse.class))),
            @ApiResponse(responseCode = "400", description = "Validation error",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "401", description = "Authentication required",
                    content = @Content(schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "User or active legal document not found",
                    content = @Content(schema = @Schema(implementation = ApiError.class)))
    })
    public ConsentResponse record(@AuthenticationPrincipal Jwt jwt,
                                  @Valid @RequestBody ConsentRequest request,
                                  HttpServletRequest httpRequest) {
        return service.record(AuthenticatedUser.id(jwt), request,
                httpRequest.getRemoteAddr(), httpRequest.getHeader(HttpHeaders.USER_AGENT));
    }
}

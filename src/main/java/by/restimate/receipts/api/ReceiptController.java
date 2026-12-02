package by.restimate.receipts.api;

import by.restimate.receipts.application.ReceiptService;
import by.restimate.receipts.domain.Receipt;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.*;

@RestController
@RequestMapping("/api/v1/projects/{projectId}/receipts")
@RequiredArgsConstructor
public class ReceiptController {
    private final ReceiptService service;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Receipt upload(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId, @RequestPart("file") MultipartFile file) throws IOException {
        return service.upload(UUID.fromString(jwt.getSubject()), projectId, file);
    }

    @GetMapping
    public List<Receipt> list(@AuthenticationPrincipal Jwt jwt, @PathVariable UUID projectId) {
        return service.list(UUID.fromString(jwt.getSubject()), projectId);
    }
}

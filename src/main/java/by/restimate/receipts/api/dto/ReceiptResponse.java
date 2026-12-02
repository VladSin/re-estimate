package by.restimate.receipts.api.dto;

import by.restimate.receipts.domain.Receipt;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Schema(name = "ReceiptResponse", description = "Receipt metadata. The internal storage key is never exposed.")
public record ReceiptResponse(
        UUID id,
        UUID projectId,
        String originalFilename,
        String contentType,
        long fileSize,
        String sha256,
        String merchant,
        LocalDate receiptDate,
        String receiptNumber,
        BigDecimal totalAmount,
        String status,
        Instant createdAt,
        UUID expenseId,
        List<ReceiptItemResponse> items) {

    public static ReceiptResponse from(Receipt receipt, List<ReceiptItemResponse> items, UUID expenseId) {
        return new ReceiptResponse(receipt.getId(), receipt.getProjectId(), receipt.getOriginalFilename(),
                receipt.getContentType(), receipt.getFileSize(), receipt.getSha256(), receipt.getMerchant(),
                receipt.getReceiptDate(), receipt.getReceiptNumber(), receipt.getTotalAmount(), receipt.getStatus(),
                receipt.getCreatedAt(), expenseId, items);
    }
}

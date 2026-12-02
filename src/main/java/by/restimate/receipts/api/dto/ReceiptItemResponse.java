package by.restimate.receipts.api.dto;

import by.restimate.receipts.domain.ReceiptItem;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.util.UUID;

@Schema(name = "ReceiptItemResponse", description = "Line item extracted from a receipt draft")
public record ReceiptItemResponse(
        UUID id,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal lineTotal,
        String suggestedCategory,
        BigDecimal confidence) {

    public static ReceiptItemResponse from(ReceiptItem item) {
        return new ReceiptItemResponse(item.getId(), item.getDescription(), item.getQuantity(),
                item.getUnitPrice(), item.getLineTotal(), item.getSuggestedCategory(), item.getConfidence());
    }
}

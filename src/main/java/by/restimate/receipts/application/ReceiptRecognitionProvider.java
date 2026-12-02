package by.restimate.receipts.application;

import java.nio.file.Path;
import java.util.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public interface ReceiptRecognitionProvider {
    RecognitionResult recognize(Path image) throws Exception;

    record RecognitionResult(String merchant, LocalDate receiptDate, String receiptNumber, BigDecimal total,
                             List<RecognizedItem> items, String provider, String modelVersion) {
    }

    record RecognizedItem(String description, BigDecimal quantity, BigDecimal unitPrice, BigDecimal lineTotal,
                          String category, BigDecimal confidence) {
    }
}

package by.restimate.receipts.infrastructure;

import by.restimate.receipts.application.ReceiptRecognitionProvider;
import org.springframework.context.annotation.Primary;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;

@Component
@Primary
@Profile({"local", "test", "prod"})
public class DisabledReceiptRecognitionProvider implements ReceiptRecognitionProvider {
    public RecognitionResult recognize(Path image) {
        throw new UnsupportedOperationException("OCR provider is not configured. Configure the local PaddleOCR adapter before enabling receipt recognition.");
    }
}

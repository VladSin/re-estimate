package by.restimate.receipts.application;

import by.restimate.files.application.FileStorage;
import by.restimate.receipts.domain.Receipt;
import by.restimate.receipts.infrastructure.ReceiptRepository;
import by.restimate.projects.application.ProjectService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;
import java.io.*;

@Service
@RequiredArgsConstructor
public class ReceiptService {
    private final FileStorage storage;
    private final ReceiptRepository receipts;
    private final ProjectService projects;
    @Value("${app.upload.max-bytes:10485760}")
    private long maxBytes;

    @Transactional
    public Receipt upload(UUID userId, UUID projectId, MultipartFile file) throws IOException {
        projects.getOwned(projectId, userId);
        if (file.isEmpty() || file.getSize() > maxBytes)
            throw new IllegalArgumentException("File is empty or exceeds upload limit");
        String type = file.getContentType();
        if (type == null || !Set.of("image/jpeg", "image/png", "image/webp", "application/pdf").contains(type))
            throw new IllegalArgumentException("Unsupported receipt file type");
        FileStorage.StoredFile saved = storage.store(file.getInputStream(), file.getOriginalFilename(), type, file.getSize());
        try {
            Receipt r = new Receipt();
            r.setProjectId(projectId);
            r.setUploadedBy(userId);
            r.setStorageKey(saved.storageKey());
            r.setOriginalFilename(safeName(file.getOriginalFilename()));
            r.setContentType(type);
            r.setFileSize(saved.size());
            r.setSha256(saved.sha256());
            return receipts.save(r);
        } catch (RuntimeException ex) {
            try {
                storage.delete(saved.storageKey());
            } catch (IOException cleanupError) {
                ex.addSuppressed(cleanupError);
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public List<Receipt> list(UUID userId, UUID projectId) {
        projects.getOwned(projectId, userId);
        return receipts.findAllByProjectIdOrderByCreatedAtDesc(projectId);
    }

    private String safeName(String name) {
        if (name == null) return "receipt";
        return name.replace("/", "_").replace("\\", "_").replace("\r", "_").replace("\n", "_").substring(0, Math.min(name.length(), 180));
    }
}

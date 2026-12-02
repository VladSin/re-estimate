package by.restimate.files.application;

import java.io.InputStream;
import java.io.IOException;

public interface FileStorage {
    StoredFile store(InputStream input, String originalName, String contentType, long size) throws IOException;

    InputStream read(String storageKey) throws IOException;

    void delete(String storageKey) throws IOException;

    record StoredFile(String storageKey, String sha256, long size, String contentType) {
    }
}

package by.restimate.files.infrastructure;

import by.restimate.files.application.FileStorage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.*;
import java.nio.file.*;
import java.security.*;
import java.util.*;

@Component
public class LocalFileStorage implements FileStorage {
    private final Path root;

    public LocalFileStorage(@Value("${app.storage.local-root:./var/private-files}") String root) throws IOException {
        this.root = Path.of(root).toAbsolutePath().normalize();
        Files.createDirectories(this.root);
    }

    public StoredFile store(InputStream input, String name, String contentType, long size) throws IOException {
        String key = UUID.randomUUID().toString();
        Path target = root.resolve(key).normalize();
        if (!target.startsWith(root)) throw new SecurityException("Invalid storage key");
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        try (OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE_NEW)) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = input.read(buf)) > 0) {
                digest.update(buf, 0, n);
                out.write(buf, 0, n);
            }
        }
        return new StoredFile(key, HexFormat.of().formatHex(digest.digest()), Files.size(target), contentType);
    }

    public InputStream read(String key) throws IOException {
        return Files.newInputStream(resolve(key));
    }

    public void delete(String key) throws IOException {
        Files.deleteIfExists(resolve(key));
    }

    private Path resolve(String key) {
        if (key == null || !key.matches("[0-9a-fA-F-]{36}")) throw new IllegalArgumentException("Invalid storage key");
        Path p = root.resolve(key).normalize();
        if (!p.startsWith(root)) throw new SecurityException("Invalid storage key");
        return p;
    }
}

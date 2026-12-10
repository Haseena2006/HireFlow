package com.hireflow.service.impl;

import com.hireflow.config.AppProperties;
import com.hireflow.exception.ApiException;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.NotFoundException;
import com.hireflow.exception.UnsupportedFileException;
import com.hireflow.service.FileStorageService;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.Pattern;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stores resumes on the local file system. Uploads are validated by size, declared type, extension AND file
 * signature, and are saved under a random UUID name so user supplied names never touch the file system.
 */
@Slf4j
@Service
public class LocalFileStorageService implements FileStorageService {

    private static final Pattern STORED_NAME = Pattern.compile("^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.pdf$");
    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final int EOF_SCAN_BYTES = 4096;

    private final Path root;
    private final long maxSizeBytes;

    public LocalFileStorageService(AppProperties props) {
        this.root = Paths.get(props.getUpload().getDir()).toAbsolutePath().normalize();
        this.maxSizeBytes = props.getUpload().getMaxSizeBytes();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create upload directory " + root, e);
        }
    }

    @Override
    public StoredFile store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("No file was uploaded");
        }
        if (file.getSize() > maxSizeBytes) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "File is too large (maximum 5 MB)");
        }
        String original = sanitiseName(file.getOriginalFilename());
        if (!original.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw new UnsupportedFileException("Only PDF files are accepted");
        }
        String declared = file.getContentType();
        if (declared == null || !declared.toLowerCase(Locale.ROOT).startsWith("application/pdf")) {
            throw new UnsupportedFileException("Only PDF files are accepted");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read upload", e);
        }
        if (!looksLikePdf(bytes)) {
            throw new UnsupportedFileException("The file content is not a valid PDF document");
        }

        String storedName = UUID.randomUUID() + ".pdf";
        Path target = resolveSafely(storedName);
        try {
            Files.write(target, bytes, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot store upload", e);
        }
        return new StoredFile(storedName, original, "application/pdf", bytes.length, sha256(bytes));
    }

    @Override
    public Resource load(String storedFilename) {
        Path path = resolveSafely(storedFilename);
        if (!Files.isRegularFile(path)) {
            throw new NotFoundException("The resume file is no longer available");
        }
        return new FileSystemResource(path);
    }

    @Override
    public void delete(String storedFilename) {
        try {
            Files.deleteIfExists(resolveSafely(storedFilename));
        } catch (IOException e) {
            log.warn("Could not delete stored file {}: {}", storedFilename, e.getMessage());
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Header must be %PDF- and an %%EOF marker must exist near the end (rejects truncated / disguised files). */
    static boolean looksLikePdf(byte[] bytes) {
        if (bytes.length < PDF_MAGIC.length + 5) {
            return false;
        }
        for (int i = 0; i < PDF_MAGIC.length; i++) {
            if (bytes[i] != PDF_MAGIC[i]) {
                return false;
            }
        }
        int from = Math.max(0, bytes.length - EOF_SCAN_BYTES);
        String tail = new String(bytes, from, bytes.length - from, StandardCharsets.ISO_8859_1);
        return tail.contains("%%EOF");
    }

    /** Keeps only the last path segment and strips control characters; used for display and download names. */
    static String sanitiseName(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BadRequestException("The uploaded file has no name");
        }
        String name = raw.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        name = name.replaceAll("[\\p{Cntrl}\"<>:*?|]", "").trim();
        if (name.isEmpty() || name.equals(".") || name.equals("..")) {
            throw new BadRequestException("The uploaded file name is invalid");
        }
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    private Path resolveSafely(String storedFilename) {
        if (storedFilename == null || !STORED_NAME.matcher(storedFilename).matches()) {
            throw new BadRequestException("Invalid file reference");
        }
        Path resolved = root.resolve(storedFilename).normalize();
        if (!resolved.startsWith(root)) {
            throw new BadRequestException("Invalid file reference");
        }
        return resolved;
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}

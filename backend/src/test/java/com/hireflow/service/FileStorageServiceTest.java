package com.hireflow.service;

import static org.junit.jupiter.api.Assertions.*;

import com.hireflow.TestData;
import com.hireflow.config.AppProperties;
import com.hireflow.exception.ApiException;
import com.hireflow.exception.BadRequestException;
import com.hireflow.exception.UnsupportedFileException;
import com.hireflow.service.FileStorageService.StoredFile;
import com.hireflow.service.impl.LocalFileStorageService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

class FileStorageServiceTest {

    @TempDir Path dir;
    private LocalFileStorageService storage;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getUpload().setDir(dir.toString());
        props.getUpload().setMaxSizeBytes(1024);
        storage = new LocalFileStorageService(props);
    }

    private long storedFileCount() throws IOException {
        try (Stream<Path> s = Files.list(dir)) {
            return s.count();
        }
    }

    @Test
    void validPdfIsStoredUnderARandomName() throws IOException {
        StoredFile stored = storage.store(new MockMultipartFile("file", "My CV.pdf", "application/pdf", TestData.pdfBytes()));

        assertEquals("My CV.pdf", stored.originalFilename());
        assertTrue(stored.storedFilename().matches("[0-9a-f-]{36}\\.pdf"));
        assertEquals(64, stored.sha256().length());
        assertEquals(1, storedFileCount());
        assertArrayEqualsOnDisk(stored);
    }

    private void assertArrayEqualsOnDisk(StoredFile stored) throws IOException {
        assertArrayEquals(TestData.pdfBytes(), Files.readAllBytes(dir.resolve(stored.storedFilename())));
    }

    @Test
    void pathComponentsInTheClientFilenameAreStripped() {
        StoredFile stored = storage.store(
                new MockMultipartFile("file", "../../etc/evil.pdf", "application/pdf", TestData.pdfBytes()));
        assertEquals("evil.pdf", stored.originalFilename());
    }

    @Test
    void executableRenamedToPdfIsRejectedByContentSignature() throws IOException {
        byte[] exe = "MZ\u0090\u0000 this is not a pdf at all, just padding bytes %%EOF".getBytes(StandardCharsets.ISO_8859_1);
        assertThrows(UnsupportedFileException.class,
                () -> storage.store(new MockMultipartFile("file", "cv.pdf", "application/pdf", exe)));
        assertEquals(0, storedFileCount());
    }

    @Test
    void truncatedPdfWithoutEofMarkerIsRejected() {
        byte[] truncated = "%PDF-1.4\n1 0 obj\n<< >>\nendobj\n".getBytes(StandardCharsets.ISO_8859_1);
        assertThrows(UnsupportedFileException.class,
                () -> storage.store(new MockMultipartFile("file", "cv.pdf", "application/pdf", truncated)));
    }

    @Test
    void wrongExtensionOrDeclaredTypeIsRejected() {
        assertThrows(UnsupportedFileException.class,
                () -> storage.store(new MockMultipartFile("file", "cv.txt", "application/pdf", TestData.pdfBytes())));
        assertThrows(UnsupportedFileException.class,
                () -> storage.store(new MockMultipartFile("file", "cv.pdf", "text/plain", TestData.pdfBytes())));
        assertThrows(UnsupportedFileException.class,
                () -> storage.store(new MockMultipartFile("file", "cv.pdf.exe", "application/pdf", TestData.pdfBytes())));
    }

    @Test
    void emptyUploadIsRejected() {
        assertThrows(BadRequestException.class,
                () -> storage.store(new MockMultipartFile("file", "cv.pdf", "application/pdf", new byte[0])));
    }

    @Test
    void oversizedUploadIsRejectedWith413() {
        byte[] big = new byte[2048];
        ApiException ex = assertThrows(ApiException.class,
                () -> storage.store(new MockMultipartFile("file", "cv.pdf", "application/pdf", big)));
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, ex.getStatus());
    }

    @Test
    void storedFilesCanBeLoadedAndDeletedButTraversalNamesAreRefused() {
        StoredFile stored = storage.store(new MockMultipartFile("file", "cv.pdf", "application/pdf", TestData.pdfBytes()));
        assertTrue(storage.load(stored.storedFilename()).exists());

        assertThrows(BadRequestException.class, () -> storage.load("../secret.pdf"));
        assertThrows(BadRequestException.class, () -> storage.load("not-a-uuid.pdf"));

        storage.delete(stored.storedFilename());
        assertThrows(com.hireflow.exception.NotFoundException.class, () -> storage.load(stored.storedFilename()));
    }
}

package io.transportproject.Transport.service.storage;

import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.entity.StorageProvider;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class LocalDocumentStorageServiceTest {

    private static final long MAX_BYTES = 5L * 1024 * 1024;

    @TempDir
    Path tempDir;

    @Test
    void storeAndLoadValidPdfJpegAndPng() throws IOException {
        LocalDocumentStorageService storage = new LocalDocumentStorageService(tempDir.toString());

        byte[] pdfBytes = "%PDF-1.4 test".getBytes();
        StoredDocumentFile pdf = storage.store(
                new MockMultipartFile("file", "../secret/rg.pdf", "application/pdf", pdfBytes),
                1L,
                DocumentType.RG
        );
        assertEquals("rg.pdf", pdf.originalFileName());
        assertTrue(pdf.storedFileName().endsWith(".pdf"));
        assertEquals("application/pdf", pdf.contentType());
        assertEquals(pdfBytes.length, pdf.size());

        StoredDocumentResource loadedPdf = storage.loadAsResource(pdf.storedFileName());
        assertEquals(MediaType.APPLICATION_PDF, loadedPdf.mediaType());
        try (InputStream in = loadedPdf.resource().getInputStream()) {
            assertArrayEquals(pdfBytes, in.readAllBytes());
        }

        StoredDocumentFile jpg = storage.store(
                new MockMultipartFile("file", "foto.jpeg", "image/jpeg", new byte[]{1, 2, 3}),
                1L,
                DocumentType.OUTROS
        );
        assertTrue(jpg.storedFileName().endsWith(".jpg"));
        assertEquals(MediaType.IMAGE_JPEG, storage.loadAsResource(jpg.storedFileName()).mediaType());

        StoredDocumentFile png = storage.store(
                new MockMultipartFile("file", "scan.png", "image/png", new byte[]{4, 5, 6}),
                1L,
                DocumentType.COMPROVANTE_RESIDENCIA
        );
        assertTrue(png.storedFileName().endsWith(".png"));
        assertEquals(MediaType.IMAGE_PNG, storage.loadAsResource(png.storedFileName()).mediaType());
    }

    @Test
    void rejectEmptyFileWithBadRequest() {
        LocalDocumentStorageService storage = new LocalDocumentStorageService(tempDir.toString());
        MockMultipartFile empty = new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]);

        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> storage.store(empty, 1L, DocumentType.RG)
        );
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
    }

    @Test
    void enforceExactFiveMegabyteBoundary() {
        LocalDocumentStorageService storage = new LocalDocumentStorageService(tempDir.toString());

        byte[] exactLimit = new byte[(int) MAX_BYTES];
        exactLimit[0] = 1;
        StoredDocumentFile ok = storage.store(
                new MockMultipartFile("file", "ok.pdf", "application/pdf", exactLimit),
                1L,
                DocumentType.RG
        );
        assertEquals(MAX_BYTES, ok.size());

        byte[] overLimit = new byte[(int) MAX_BYTES + 1];
        MockMultipartFile tooBig = new MockMultipartFile("file", "big.pdf", "application/pdf", overLimit);
        ResponseStatusException ex = assertThrows(
                ResponseStatusException.class,
                () -> storage.store(tooBig, 1L, DocumentType.RG)
        );
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, ex.getStatusCode());
    }

    @Test
    void rejectDisallowedMimeTypes() {
        LocalDocumentStorageService storage = new LocalDocumentStorageService(tempDir.toString());

        for (String mime : new String[]{"text/plain", "text/html"}) {
            MockMultipartFile invalid = new MockMultipartFile("file", "bad.txt", mime, "hello".getBytes());
            ResponseStatusException ex = assertThrows(
                    ResponseStatusException.class,
                    () -> storage.store(invalid, 1L, DocumentType.RG)
            );
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        }
    }

    @Test
    void rejectPathTraversalAndMissingFiles() {
        LocalDocumentStorageService storage = new LocalDocumentStorageService(tempDir.toString());

        for (String badName : new String[]{"../pom.xml", "sub/file.pdf"}) {
            ResponseStatusException ex = assertThrows(
                    ResponseStatusException.class,
                    () -> storage.loadAsResource(badName)
            );
            assertEquals(HttpStatus.BAD_REQUEST, ex.getStatusCode());
        }

        ResponseStatusException missing = assertThrows(
                ResponseStatusException.class,
                () -> storage.loadAsResource("does-not-exist.pdf")
        );
        assertEquals(HttpStatus.NOT_FOUND, missing.getStatusCode());
    }

    @Test
    void deleteByFilePathDeletesLocalAndIgnoresExternalUrls() {
        LocalDocumentStorageService storage = new LocalDocumentStorageService(tempDir.toString());
        StoredDocumentFile stored = storage.store(
                new MockMultipartFile("file", "rg.pdf", "application/pdf", "%PDF".getBytes()),
                1L,
                DocumentType.RG
        );
        Path diskPath = tempDir.resolve(stored.storedFileName());
        assertTrue(Files.exists(diskPath));

        storage.deleteByFilePath("https://drive.google.com/file");
        assertTrue(Files.exists(diskPath));

        storage.deleteByFilePath("http://localhost:8080/documents/files/" + stored.storedFileName());
        assertFalse(Files.exists(diskPath));
    }

    @Test
    void providerUrlResolutionAndDeleteByKeyWorkSafely() {
        LocalDocumentStorageService storage = new LocalDocumentStorageService(tempDir.toString());
        assertEquals(StorageProvider.LOCAL, storage.getProvider());
        assertEquals(
                "http://localhost:8080/documents/files/abc.pdf",
                storage.resolvePublicUrl("abc.pdf", "http://localhost:8080/")
        );

        StoredDocumentFile stored = storage.store(
                new MockMultipartFile("file", "doc.pdf", "application/pdf", "%PDF".getBytes()),
                1L,
                DocumentType.RG
        );
        Path diskPath = tempDir.resolve(stored.storedFileName());
        assertTrue(Files.exists(diskPath));

        storage.deleteByKey("../escape.pdf");
        assertTrue(Files.exists(diskPath));

        storage.deleteByKey(stored.storedFileName());
        assertFalse(Files.exists(diskPath));
    }
}

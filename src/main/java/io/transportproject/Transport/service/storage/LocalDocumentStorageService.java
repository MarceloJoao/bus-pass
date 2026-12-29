package io.transportproject.Transport.service.storage;

import io.transportproject.Transport.entity.DocumentType;
import io.transportproject.Transport.entity.StorageProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class LocalDocumentStorageService implements DocumentStorageService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final String LOCAL_FILE_ROUTE_PREFIX = "/documents/files/";

    private static final Map<String, String> ALLOWED_MIME_EXTENSIONS = Map.of(
            MediaType.APPLICATION_PDF_VALUE, ".pdf",
            MediaType.IMAGE_JPEG_VALUE, ".jpg",
            MediaType.IMAGE_PNG_VALUE, ".png"
    );

    private static final Map<String, MediaType> EXTENSION_MEDIA_TYPES = Map.of(
            ".pdf", MediaType.APPLICATION_PDF,
            ".jpg", MediaType.IMAGE_JPEG,
            ".jpeg", MediaType.IMAGE_JPEG,
            ".png", MediaType.IMAGE_PNG
    );

    private final Path rootDir;

    public LocalDocumentStorageService(
            @Value("${app.storage.local-dir:uploads/documents}") String storageDir
    ) {
        this.rootDir = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    @Override
    public StorageProvider getProvider() {
        return StorageProvider.LOCAL;
    }

    @Override
    public StoredDocumentFile store(MultipartFile file, Long userId, DocumentType type) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O arquivo selecionado está vazio.");
        }

        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ResponseStatusException(
                    HttpStatus.PAYLOAD_TOO_LARGE,
                    "O arquivo é muito grande. O limite máximo é de 5MB."
            );
        }

        String contentType = file.getContentType();
        if (contentType == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Formato inválido. Aceitamos apenas PDF, JPG ou PNG."
            );
        }

        String normalizedMime = contentType.trim().toLowerCase(Locale.ROOT);
        String extension = ALLOWED_MIME_EXTENSIONS.get(normalizedMime);
        if (extension == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Formato inválido. Aceitamos apenas PDF, JPG ou PNG."
            );
        }

        String originalFileName = sanitizeFileName(file.getOriginalFilename(), extension);
        String storedFileName = UUID.randomUUID() + extension;
        Path targetPath = resolveSafePath(storedFileName);

        try {
            Files.createDirectories(rootDir);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Não foi possível armazenar o arquivo.",
                    ex
            );
        }

        return new StoredDocumentFile(originalFileName, storedFileName, normalizedMime, file.getSize());
    }

    @Override
    public StoredDocumentResource loadAsResource(String storedFileName) {
        Path targetPath = resolveSafePath(storedFileName);
        if (!Files.isRegularFile(targetPath)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Arquivo não encontrado.");
        }

        try {
            Resource resource = new UrlResource(targetPath.toUri());
            MediaType mediaType = resolveMediaType(storedFileName);
            return new StoredDocumentResource(resource, mediaType, storedFileName);
        } catch (MalformedURLException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome de arquivo inválido.", ex);
        }
    }

    @Override
    public String resolvePublicUrl(String storedFileName, String baseUrl) {
        String normalizedBase = baseUrl != null && baseUrl.endsWith("/")
                ? baseUrl.substring(0, baseUrl.length() - 1)
                : (baseUrl == null ? "" : baseUrl);
        return normalizedBase + LOCAL_FILE_ROUTE_PREFIX + storedFileName;
    }

    @Override
    public void deleteByKey(String storageKey) {
        if (storageKey == null || storageKey.isBlank()
                || storageKey.contains("/")
                || storageKey.contains("\\")
                || storageKey.contains("..")) {
            return;
        }

        Path targetPath = rootDir.resolve(storageKey).normalize();
        if (!targetPath.startsWith(rootDir)) {
            return;
        }

        try {
            Files.deleteIfExists(targetPath);
        } catch (IOException ignored) {
            // Best-effort cleanup for replaced or deleted local files.
        }
    }

    @Override
    public void deleteByFilePath(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return;
        }

        int markerIndex = filePath.indexOf(LOCAL_FILE_ROUTE_PREFIX);
        if (markerIndex < 0) {
            return;
        }

        String storedFileName = filePath.substring(markerIndex + LOCAL_FILE_ROUTE_PREFIX.length());
        int queryIndex = storedFileName.indexOf('?');
        if (queryIndex >= 0) {
            storedFileName = storedFileName.substring(0, queryIndex);
        }

        deleteByKey(storedFileName);
    }

    private Path resolveSafePath(String storedFileName) {
        if (storedFileName == null
                || storedFileName.isBlank()
                || storedFileName.contains("/")
                || storedFileName.contains("\\")
                || storedFileName.contains("..")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome de arquivo inválido.");
        }

        Path targetPath = rootDir.resolve(storedFileName).normalize();
        if (!targetPath.startsWith(rootDir)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nome de arquivo inválido.");
        }

        return targetPath;
    }

    private String sanitizeFileName(String rawName, String fallbackExtension) {
        if (rawName == null || rawName.isBlank()) {
            return "documento" + fallbackExtension;
        }

        String normalized = rawName.replace('\\', '/');
        int lastSlash = normalized.lastIndexOf('/');
        String baseName = lastSlash >= 0 ? normalized.substring(lastSlash + 1) : normalized;
        baseName = baseName.trim();
        return baseName.isEmpty() ? "documento" + fallbackExtension : baseName;
    }

    private MediaType resolveMediaType(String fileName) {
        String lower = fileName.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, MediaType> entry : EXTENSION_MEDIA_TYPES.entrySet()) {
            if (lower.endsWith(entry.getKey())) {
                return entry.getValue();
            }
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }
}

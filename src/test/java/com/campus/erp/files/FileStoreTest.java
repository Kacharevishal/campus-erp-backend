package com.campus.erp.files;

import com.campus.erp.common.ApiException;
import com.campus.erp.config.CampusProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileStoreTest {

    @TempDir
    Path tempDir;

    private FileStore store;

    @BeforeEach
    void setUp() {
        CampusProperties properties = new CampusProperties();
        properties.getFiles().setDirectory(tempDir.toString());
        properties.getFiles().setMaxBytes(1024);
        store = new FileStore(properties);
    }

    @Test
    void acceptsAllowedPdf() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "report.pdf", "application/pdf", "hello".getBytes());
        String key = assertDoesNotThrow(() -> store.save(file));
        assertTrue(key.endsWith("-report.pdf") || key.contains("report.pdf"));
    }

    @Test
    void rejectsDisallowedExtension() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "malware.exe", "application/octet-stream", "MZ".getBytes());
        ApiException exception = assertThrows(ApiException.class, () -> store.save(file));
        assertTrue(exception.getMessage().toLowerCase().contains("type"));
    }

    @Test
    void rejectsOversizedFile() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "big.pdf", "application/pdf", new byte[2048]);
        ApiException exception = assertThrows(ApiException.class, () -> store.save(file));
        assertTrue(exception.getMessage().toLowerCase().contains("size"));
    }
}

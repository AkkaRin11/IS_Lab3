package ru.akkarin.is_lab2.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.akkarin.is_lab2.domain.ImportHistory;
import ru.akkarin.is_lab2.enm.ImportStatus;
import ru.akkarin.is_lab2.repository.ImportHistoryRepository;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ImportHistoryService {

    private final ImportHistoryRepository repository;
    private final MinioService minioService;
    private final ImportService importService;

    public int processImport(InputStream fileStream, String fileName, String username) {
        String objectName = "import_" + System.currentTimeMillis() + "_" + fileName;

        // 1. Upload to MinIO (Non-transactional step)
        try {
            minioService.uploadFile(objectName, fileStream, "application/xml");
        } catch (Exception e) {
            log.error("Failed to upload file to MinIO", e);
            throw new RuntimeException("Failed to upload file to storage", e);
        }

        // 2. Execute DB Transaction (Parsing + Saving Entities + Saving History)
        try {
            return executeImportTransaction(objectName, fileName, username);
        } catch (Exception e) {
            log.error("Import transaction failed, rolling back MinIO file", e);
            // 3. Compensating Transaction: Delete file from MinIO
            try {
                minioService.deleteFile(objectName);
            } catch (Exception deleteEx) {
                log.error("Failed to delete file during rollback", deleteEx);
            }
            throw new RuntimeException("Import failed: " + e.getMessage(), e);
        }
    }

    @Transactional
    protected int executeImportTransaction(String objectName, String fileName, String username) throws Exception {
        // Read file from MinIO to ensure we process what we stored
        try (InputStream stream = minioService.getFile(objectName)) {
            int count = importService.importFromXml(stream);

            saveHistoryRecord(fileName, objectName, username, ImportStatus.SUCCESS, count);
            return count;
        } catch (Exception e) {
            // We must mark history as FAILED if we want to keep a record of attempt,
            // BUT the requirement says "transactional relative to insertion".
            // If the insertion fails, the whole DB transaction rolls back, so no history
            // would be saved.
            // However, the prompt says "Committed to DB... transactionally".
            // If we want to save a "FAILED" record, we'd need a separate transaction.
            // But usually 2PC implies "All or Nothing".
            // The user prompt: "Сохранение загруженных файлов ... должно быть реализовано
            // транзакционно по отношению к операциям ... вставку объектов".
            // Implementation: If Insert Persons Fails -> Rollback DB -> Delete File.
            // (Nothing remains).
            // This is "All or Nothing".
            // If the user WANTS a log of failure, that's outside the "transactional insert"
            // scope.
            // Let's stick to "All or Nothing".
            throw e;
        }
    }

    @Transactional
    public void recordHistory(String username, boolean success, int importedCount) {
        saveHistoryRecord("unknown", "unknown", username, success ? ImportStatus.SUCCESS : ImportStatus.FAILED,
                importedCount);
    }

    // Kept separate for internal use if needed, but mainly private now
    private void saveHistoryRecord(String fileName, String objectName, String username, ImportStatus status,
            int count) {
        ImportHistory history = new ImportHistory();
        history.setFileName(fileName);
        history.setObjectName(objectName);
        history.setUsername(username);
        history.setStatus(status);
        history.setCountAdded(count);
        // timestamp set by @PrePersist
        repository.save(history);
    }

    public List<ImportHistory> findAllHistories() {
        return repository.findAll().stream()
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .toList();
    }

    public List<ImportHistory> findByUsername(String username) {
        return repository.findAll().stream()
                .filter(h -> h.getUsername().equals(username))
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .toList();
    }

    public InputStream getImportFile(String objectName) {
        return minioService.getFile(objectName);
    }
}

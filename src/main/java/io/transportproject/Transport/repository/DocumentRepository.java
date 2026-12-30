package io.transportproject.Transport.repository;

import io.transportproject.Transport.entity.Document;
import io.transportproject.Transport.entity.DocumentStatus;
import io.transportproject.Transport.entity.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {

    List<Document> findByUserId(Long userId);

    List<Document> findByStatus(DocumentStatus status);

    List<Document> findByType(DocumentType type);

    @Query("""
            SELECT d.status AS status, COUNT(d) AS total
            FROM Document d
            GROUP BY d.status
            """)
    List<DocumentStatusCountProjection> countDocumentsByStatus();

    interface DocumentStatusCountProjection {
        DocumentStatus getStatus();
        long getTotal();
    }
}

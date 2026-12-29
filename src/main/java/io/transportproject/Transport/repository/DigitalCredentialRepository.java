package io.transportproject.Transport.repository;

import io.transportproject.Transport.entity.CredentialStatus;
import io.transportproject.Transport.entity.DigitalCredential;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface DigitalCredentialRepository extends JpaRepository<DigitalCredential, Long> {

    Optional<DigitalCredential> findByUserId(Long userId);

    Optional<DigitalCredential> findByQrCodeToken(String qrCodeToken);

    long countByStatusAndValidUntilAfter(CredentialStatus status, LocalDateTime now);

    long countByStatus(CredentialStatus status);

    @Query("""
            SELECT COUNT(dc)
            FROM DigitalCredential dc
            WHERE dc.status = io.transportproject.Transport.entity.CredentialStatus.EXPIRADA
               OR (dc.status = io.transportproject.Transport.entity.CredentialStatus.ATIVA AND dc.validUntil <= :now)
            """)
    long countEffectiveExpired(@Param("now") LocalDateTime now);
}

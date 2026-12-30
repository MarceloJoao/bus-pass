package io.transportproject.Transport.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Table(name = "digital_credentials")
@Data
public class DigitalCredential {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "qr_code_token", nullable = false, unique = true, length = 64)
    private String qrCodeToken;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private CredentialStatus status;

    @Column(name = "issued_at", nullable = false)
    private LocalDateTime issuedAt;

    @Column(name = "valid_until", nullable = false)
    private LocalDateTime validUntil;

    @Column(name = "revocation_reason", length = 500)
    private String revocationReason;

    @Column(name = "manually_revoked", nullable = false)
    private boolean manuallyRevoked = false;
}

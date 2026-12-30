package io.transportproject.Transport.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.Set;

@Entity
@Table(name = "student_profiles")
@Data
public class StudentProfile {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @Column(name = "institute_name", nullable = false, length = 160)
    private String instituteName;

    @Column(name = "course_name", nullable = false, length = 160)
    private String courseName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private StudyShift shift;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    /**
     * Future-proofing hook for multi-shift support without breaking the single-shift contract.
     */
    public Set<StudyShift> getActiveShifts() {
        return shift == null ? Set.of() : EnumSet.of(shift);
    }
}

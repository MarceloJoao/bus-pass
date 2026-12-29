package io.transportproject.Transport.repository;

import io.transportproject.Transport.entity.StudentProfile;
import io.transportproject.Transport.entity.StudyShift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {

    Optional<StudentProfile> findByUserId(Long userId);

    boolean existsByUserId(Long userId);

    @Query("""
            SELECT sp.instituteName AS instituteName, COUNT(sp) AS studentCount
            FROM StudentProfile sp
            GROUP BY sp.instituteName
            ORDER BY COUNT(sp) DESC, sp.instituteName ASC
            """)
    List<InstituteCountProjection> countStudentsByInstitute();

    @Query("""
            SELECT sp.shift AS shift, COUNT(sp) AS studentCount
            FROM StudentProfile sp
            GROUP BY sp.shift
            """)
    List<ShiftCountProjection> countStudentsByShift();

    @Query("""
            SELECT sp.instituteName AS instituteName, sp.shift AS shift, COUNT(sp) AS studentCount
            FROM StudentProfile sp
            GROUP BY sp.instituteName, sp.shift
            ORDER BY sp.instituteName ASC, sp.shift ASC
            """)
    List<InstituteShiftCountProjection> countStudentsByInstituteAndShift();

    interface InstituteCountProjection {
        String getInstituteName();
        long getStudentCount();
    }

    interface ShiftCountProjection {
        StudyShift getShift();
        long getStudentCount();
    }

    interface InstituteShiftCountProjection {
        String getInstituteName();
        StudyShift getShift();
        long getStudentCount();
    }
}

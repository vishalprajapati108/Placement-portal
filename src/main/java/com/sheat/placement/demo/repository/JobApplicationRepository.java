package com.sheat.placement.demo.repository;

import com.sheat.placement.demo.entity.JobApplication;
import com.sheat.placement.demo.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    List<JobApplication> findByStudentId(Long studentId);

    List<JobApplication> findByJobId(Long jobId);

    boolean existsByJobIdAndStudentId(Long jobId, Long studentId);

    long countByStatus(ApplicationStatus status);

    @Query("""
            SELECT COUNT(DISTINCT application.student.id)
            FROM JobApplication application
            WHERE application.status = :status
            """)
    long countDistinctStudentsByStatus(@Param("status") ApplicationStatus status);

    @Query("""
            SELECT MAX(application.job.packageLpa)
            FROM JobApplication application
            WHERE application.status = :status
            """)
    Double findHighestPackageByStatus(@Param("status") ApplicationStatus status);

    @Query("""
            SELECT AVG(application.job.packageLpa)
            FROM JobApplication application
            WHERE application.status = :status
            """)
    Double findAveragePackageByStatus(@Param("status") ApplicationStatus status);

    @Query("""
            SELECT company.name AS companyName, COUNT(application.id) AS selectedCount
            FROM JobApplication application
            JOIN application.job job
            JOIN job.company company
            WHERE application.status = :status
            GROUP BY company.id, company.name
            ORDER BY company.name
            """)
    List<CompanyPlacementCount> findCompanyPlacementCounts(@Param("status") ApplicationStatus status);

    @Query("""
            SELECT application.status AS status, COUNT(application.id) AS applicationCount
            FROM JobApplication application
            GROUP BY application.status
            ORDER BY application.status
            """)
    List<StatusApplicationCount> countApplicationsGroupedByStatus();

    @Query("""
            SELECT student.name AS studentName,
                   student.enrollmentNo AS enrollmentNo,
                   student.branch AS branch,
                   company.name AS companyName,
                   job.title AS jobTitle,
                   job.packageLpa AS packageLpa
            FROM JobApplication application
            JOIN application.student student
            JOIN application.job job
            JOIN job.company company
            WHERE application.status = :status
            ORDER BY student.name
            """)
    List<PlacedStudentData> findPlacedStudents(@Param("status") ApplicationStatus status);

    interface CompanyPlacementCount {
        String getCompanyName();

        Long getSelectedCount();
    }

    interface StatusApplicationCount {
        ApplicationStatus getStatus();

        Long getApplicationCount();
    }

    interface PlacedStudentData {
        String getStudentName();

        String getEnrollmentNo();

        String getBranch();

        String getCompanyName();

        String getJobTitle();

        Double getPackageLpa();
    }
}

package com.sheat.placement.demo.repository;

import com.sheat.placement.demo.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByCompanyId(Long companyId);

    @Query("""
            SELECT j FROM Job j
            WHERE j.company.approved = true
              AND j.lastDate >= :today
              AND (j.minCgpa IS NULL OR j.minCgpa <= :cgpa)
            """)
    List<Job> findEligibleJobs(@Param("cgpa") Double cgpa, @Param("today") LocalDate today);
}

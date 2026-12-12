package com.sheat.placement.demo.service;

import com.sheat.placement.demo.entity.Company;
import com.sheat.placement.demo.entity.StudentProfile;
import com.sheat.placement.demo.enums.ApplicationStatus;
import com.sheat.placement.demo.exception.ResourceNotFoundException;
import com.sheat.placement.demo.repository.CompanyRepository;
import com.sheat.placement.demo.repository.JobApplicationRepository;
import com.sheat.placement.demo.repository.JobRepository;
import com.sheat.placement.demo.repository.StudentProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final StudentProfileRepository studentProfileRepository;
    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final JobApplicationRepository jobApplicationRepository;

    @Transactional(readOnly = true)
    public DashboardStats getStats() {
        Double highestPackage = jobApplicationRepository.findHighestPackageByStatus(ApplicationStatus.SELECTED);
        Double averagePackage = jobApplicationRepository.findAveragePackageByStatus(ApplicationStatus.SELECTED);
        return new DashboardStats(
                studentProfileRepository.count(),
                companyRepository.count(),
                jobRepository.count(),
                jobApplicationRepository.countDistinctStudentsByStatus(ApplicationStatus.SELECTED),
                highestPackage == null ? 0.0 : highestPackage,
                averagePackage == null ? 0.0 : averagePackage);
    }

    @Transactional(readOnly = true)
    public List<JobApplicationRepository.CompanyPlacementCount> getCompanyWisePlacements() {
        return jobApplicationRepository.findCompanyPlacementCounts(ApplicationStatus.SELECTED);
    }

    @Transactional(readOnly = true)
    public List<JobApplicationRepository.StatusApplicationCount> getStatusWiseApplications() {
        return jobApplicationRepository.countApplicationsGroupedByStatus();
    }

    @Transactional(readOnly = true)
    public List<Company> listCompanies() {
        return companyRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
    }

    @Transactional
    public Company approveCompany(Long companyId) {
        Company company = getCompany(companyId);
        company.setApproved(true);
        return companyRepository.save(company);
    }

    @Transactional
    public Company rejectCompany(Long companyId) {
        Company company = getCompany(companyId);
        company.setApproved(false);
        return companyRepository.save(company);
    }

    @Transactional(readOnly = true)
    public List<StudentProfile> listStudents() {
        return studentProfileRepository.findAll(Sort.by(Sort.Direction.ASC, "name"));
    }

    @Transactional
    public StudentProfile toggleStudentVerified(Long studentId) {
        StudentProfile student = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Student not found."));
        student.setVerified(!student.isVerified());
        return studentProfileRepository.save(student);
    }

    @Transactional(readOnly = true)
    public List<JobApplicationRepository.PlacedStudentData> getPlacedStudents() {
        return jobApplicationRepository.findPlacedStudents(ApplicationStatus.SELECTED);
    }

    private Company getCompany(Long companyId) {
        return companyRepository.findById(companyId)
                .orElseThrow(() -> new ResourceNotFoundException("Company not found."));
    }

    public record DashboardStats(
            long totalStudents,
            long totalCompanies,
            long totalJobs,
            long placedStudents,
            double highestPackage,
            double averagePackage) {
    }
}

package com.sheat.placement.demo.service;

import com.sheat.placement.demo.dto.JobForm;
import com.sheat.placement.demo.entity.Company;
import com.sheat.placement.demo.entity.InterviewSchedule;
import com.sheat.placement.demo.entity.Job;
import com.sheat.placement.demo.entity.JobApplication;
import com.sheat.placement.demo.entity.StudentProfile;
import com.sheat.placement.demo.enums.ApplicationStatus;
import com.sheat.placement.demo.exception.BadRequestException;
import com.sheat.placement.demo.exception.ResourceNotFoundException;
import com.sheat.placement.demo.repository.CompanyRepository;
import com.sheat.placement.demo.repository.InterviewScheduleRepository;
import com.sheat.placement.demo.repository.JobApplicationRepository;
import com.sheat.placement.demo.repository.JobRepository;
import com.sheat.placement.demo.repository.StudentProfileRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class CompanyService {

    @PersistenceContext
    private EntityManager entityManager;

    private final CompanyRepository companyRepository;
    private final JobRepository jobRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final InterviewScheduleRepository interviewScheduleRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final EmailService emailService;

    public CompanyService(
            CompanyRepository companyRepository,
            JobRepository jobRepository,
            JobApplicationRepository jobApplicationRepository,
            InterviewScheduleRepository interviewScheduleRepository,
            StudentProfileRepository studentProfileRepository,
            EmailService emailService) {
        this.companyRepository = companyRepository;
        this.jobRepository = jobRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.interviewScheduleRepository = interviewScheduleRepository;
        this.studentProfileRepository = studentProfileRepository;
        this.emailService = emailService;
    }

    @Transactional(readOnly = true)
    public Company getByEmail(String email) {
        return entityManager.createQuery(
                        "SELECT company FROM Company company JOIN company.user account WHERE account.email = :email",
                        Company.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Company profile not found."));
    }

    @Transactional
    public Company updateProfile(String email, Company submittedProfile) {
        Company company = getByEmail(email);
        String name = submittedProfile.getName();
        if (name == null || name.isBlank()) {
            throw new BadRequestException("Company name is required.");
        }
        if (submittedProfile.getDescription() != null && submittedProfile.getDescription().length() > 1000) {
            throw new BadRequestException("Company description must be no more than 1000 characters.");
        }

        company.setName(name.trim());
        company.setWebsite(trimToNull(submittedProfile.getWebsite()));
        company.setDescription(trimToNull(submittedProfile.getDescription()));
        return companyRepository.save(company);
    }

    @Transactional
    public Job createJob(String email, JobForm form) {
        Company company = getByEmail(email);
        if (!company.isApproved()) {
            throw new BadRequestException("Your company must be approved by the TPO before posting jobs.");
        }

        Job job = Job.builder()
                .company(company)
                .title(form.getTitle().trim())
                .description(form.getDescription().trim())
                .packageLpa(form.getPackageLpa())
                .minCgpa(form.getMinCgpa())
                .requiredSkills(form.getRequiredSkills().trim())
                .lastDate(form.getLastDate())
                .build();
        return jobRepository.save(job);
    }

    @Transactional
    public Job updateJob(Long jobId, String email, JobForm form) {
        Job job = getOwnedJob(jobId, email);
        if (!job.getCompany().isApproved()) {
            throw new BadRequestException("Your company must be approved by the TPO before updating job postings.");
        }
        job.setTitle(form.getTitle().trim());
        job.setDescription(form.getDescription().trim());
        job.setPackageLpa(form.getPackageLpa());
        job.setMinCgpa(form.getMinCgpa());
        job.setRequiredSkills(form.getRequiredSkills().trim());
        job.setLastDate(form.getLastDate());
        return jobRepository.save(job);
    }

    @Transactional
    public void deleteJob(Long jobId, String email) {
        Job job = getOwnedJob(jobId, email);
        jobRepository.delete(job);
    }

    @Transactional(readOnly = true)
    public List<Job> getMyJobs(String email) {
        Company company = getByEmail(email);
        return jobRepository.findByCompanyId(company.getId());
    }

    @Transactional(readOnly = true)
    public List<JobApplication> getApplicants(Long jobId, String email) {
        getOwnedJob(jobId, email);
        return jobApplicationRepository.findByJobId(jobId);
    }

    @Transactional
    public JobApplication updateStatus(Long applicationId, String email, ApplicationStatus status) {
        if (status == null) {
            throw new BadRequestException("Choose an application status.");
        }
        JobApplication application = getOwnedApplication(applicationId, email);
        application.setStatus(status);
        JobApplication updatedApplication = jobApplicationRepository.save(application);
        Job job = application.getJob();
        StudentProfile student = application.getStudent();
        emailService.sendStatusUpdate(
                student.getUser().getEmail(),
                student.getName(),
                job.getTitle(),
                job.getCompany().getName(),
                status);
        return updatedApplication;
    }

    @Transactional
    public InterviewSchedule scheduleInterview(
            Long applicationId,
            String email,
            LocalDateTime dateTime,
            String mode,
            String link) {
        if (dateTime == null) {
            throw new BadRequestException("Choose an interview date and time.");
        }
        if (mode == null || mode.isBlank()) {
            throw new BadRequestException("Interview mode is required.");
        }

        JobApplication application = getOwnedApplication(applicationId, email);
        InterviewSchedule schedule = entityManager.createQuery(
                        "SELECT schedule FROM InterviewSchedule schedule WHERE schedule.application.id = :applicationId",
                        InterviewSchedule.class)
                .setParameter("applicationId", applicationId)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst()
                .orElseGet(InterviewSchedule::new);

        schedule.setApplication(application);
        schedule.setDateTime(dateTime);
        schedule.setMode(mode.trim());
        schedule.setLink(trimToNull(link));
        application.setStatus(ApplicationStatus.INTERVIEW);
        jobApplicationRepository.save(application);
        InterviewSchedule savedSchedule = interviewScheduleRepository.save(schedule);
        Job job = application.getJob();
        StudentProfile student = application.getStudent();
        emailService.sendInterviewInvite(
                student.getUser().getEmail(),
                student.getName(),
                job.getTitle(),
                job.getCompany().getName(),
                dateTime,
                mode,
                link);
        return savedSchedule;
    }

    @Transactional(readOnly = true)
    public List<InterviewSchedule> getInterviewSchedules(Long jobId, String email) {
        getOwnedJob(jobId, email);
        return entityManager.createQuery(
                        "SELECT schedule FROM InterviewSchedule schedule WHERE schedule.application.job.id = :jobId",
                        InterviewSchedule.class)
                .setParameter("jobId", jobId)
                .getResultList();
    }

    @Transactional(readOnly = true)
    public Job getOwnedJob(Long jobId, String email) {
        Company company = getByEmail(email);
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found."));
        if (job.getCompany() == null || !company.getId().equals(job.getCompany().getId())) {
            throw new ResourceNotFoundException("Job not found.");
        }
        return job;
    }

    @Transactional(readOnly = true)
    public String getApplicantResumeFilename(Long studentId, String email) {
        Company company = getByEmail(email);
        List<String> resumePaths = entityManager.createQuery("""
                        SELECT student.resumePath
                        FROM JobApplication application
                        JOIN application.student student
                        WHERE application.job.company.id = :companyId
                          AND student.id = :studentId
                        """, String.class)
                .setParameter("companyId", company.getId())
                .setParameter("studentId", studentId)
                .setMaxResults(1)
                .getResultList();
        if (resumePaths.isEmpty() || resumePaths.get(0) == null || resumePaths.get(0).isBlank()) {
            throw new ResourceNotFoundException("Applicant resume not found.");
        }

        StudentProfile student = studentProfileRepository.findById(studentId)
                .orElseThrow(() -> new ResourceNotFoundException("Applicant not found."));
        return student.getResumePath();
    }

    private JobApplication getOwnedApplication(Long applicationId, String email) {
        Company company = getByEmail(email);
        JobApplication application = jobApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found."));
        if (application.getJob() == null
                || application.getJob().getCompany() == null
                || !company.getId().equals(application.getJob().getCompany().getId())) {
            throw new ResourceNotFoundException("Application not found.");
        }
        return application;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

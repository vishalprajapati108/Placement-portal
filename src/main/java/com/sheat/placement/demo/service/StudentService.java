package com.sheat.placement.demo.service;

import com.sheat.placement.demo.dto.StudentProfileForm;
import com.sheat.placement.demo.entity.Job;
import com.sheat.placement.demo.entity.JobApplication;
import com.sheat.placement.demo.entity.StudentProfile;
import com.sheat.placement.demo.enums.ApplicationStatus;
import com.sheat.placement.demo.exception.BadRequestException;
import com.sheat.placement.demo.exception.ResourceNotFoundException;
import com.sheat.placement.demo.repository.JobApplicationRepository;
import com.sheat.placement.demo.repository.JobRepository;
import com.sheat.placement.demo.repository.StudentProfileRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class StudentService {

    @PersistenceContext
    private EntityManager entityManager;

    private final StudentProfileRepository studentProfileRepository;
    private final JobRepository jobRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final FileStorageService fileStorageService;

    public StudentService(
            StudentProfileRepository studentProfileRepository,
            JobRepository jobRepository,
            JobApplicationRepository jobApplicationRepository,
            FileStorageService fileStorageService) {
        this.studentProfileRepository = studentProfileRepository;
        this.jobRepository = jobRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public StudentProfile getByEmail(String email) {
        return entityManager.createQuery(
                        "SELECT profile FROM StudentProfile profile JOIN profile.user account WHERE account.email = :email",
                        StudentProfile.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultList()
                .stream()
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("Student profile not found."));
    }

    @Transactional
    public void updateProfile(String email, StudentProfileForm form) {
        StudentProfile profile = getByEmail(email);
        profile.setName(form.getName().trim());
        profile.setEnrollmentNo(trimToNull(form.getEnrollmentNo()));
        profile.setBranch(trimToNull(form.getBranch()));
        profile.setCgpa(form.getCgpa());
        profile.setBacklogs(form.getBacklogs());
        profile.setSkills(trimToNull(form.getSkills()));
        studentProfileRepository.save(profile);
    }

    @Transactional
    public String uploadResume(String email, MultipartFile resume) {
        StudentProfile profile = getByEmail(email);
        String filename = fileStorageService.store(resume);
        profile.setResumePath(filename);
        studentProfileRepository.save(profile);
        return filename;
    }

    @Transactional(readOnly = true)
    public List<Job> getEligibleJobs(String email) {
        StudentProfile profile = getByEmail(email);
        return jobRepository.findEligibleJobs(profile.getCgpa(), LocalDate.now());
    }

    @Transactional(readOnly = true)
    public Job getJobById(Long jobId) {
        return jobRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job not found."));
    }

    public int calculateSkillMatch(String studentSkills, String jobRequiredSkills) {
        Set<String> requiredSkills = skillSet(jobRequiredSkills);
        if (requiredSkills.isEmpty()) {
            return 100;
        }

        Set<String> candidateSkills = skillSet(studentSkills);
        long matchingSkills = requiredSkills.stream().filter(candidateSkills::contains).count();
        return (int) Math.round(matchingSkills * 100.0 / requiredSkills.size());
    }

    @Transactional
    public void apply(Long jobId, String email) {
        StudentProfile profile = getByEmail(email);
        if (profile.getCgpa() == null) {
            throw new BadRequestException("Add your CGPA to your profile before applying.");
        }
        if (profile.getResumePath() == null || profile.getResumePath().isBlank()) {
            throw new BadRequestException("Upload your resume before applying.");
        }

        Job job = getJobById(jobId);
        if (jobApplicationRepository.existsByJobIdAndStudentId(jobId, profile.getId())) {
            throw new BadRequestException("You have already applied for this job.");
        }
        if (job.getLastDate() == null || job.getLastDate().isBefore(LocalDate.now())) {
            throw new BadRequestException("The application deadline for this job has passed.");
        }
        if (job.getMinCgpa() != null && profile.getCgpa() < job.getMinCgpa()) {
            throw new BadRequestException("Your CGPA does not meet the minimum requirement for this job.");
        }

        jobApplicationRepository.save(JobApplication.builder()
                .job(job)
                .student(profile)
                .status(ApplicationStatus.APPLIED)
                .build());
    }

    @Transactional(readOnly = true)
    public List<JobApplication> getMyApplications(String email) {
        StudentProfile profile = getByEmail(email);
        return jobApplicationRepository.findByStudentId(profile.getId());
    }

    private Set<String> skillSet(String skills) {
        if (skills == null || skills.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(skills.split(","))
                .map(String::trim)
                .filter(skill -> !skill.isEmpty())
                .map(skill -> skill.toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(HashSet::new));
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}

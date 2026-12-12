package com.sheat.placement.demo.controller;

import com.sheat.placement.demo.dto.JobForm;
import com.sheat.placement.demo.entity.Company;
import com.sheat.placement.demo.entity.InterviewSchedule;
import com.sheat.placement.demo.entity.Job;
import com.sheat.placement.demo.entity.JobApplication;
import com.sheat.placement.demo.enums.ApplicationStatus;
import com.sheat.placement.demo.exception.BadRequestException;
import com.sheat.placement.demo.service.CompanyService;
import com.sheat.placement.demo.service.FileStorageService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/company")
@RequiredArgsConstructor
public class CompanyController {

    private static final DateTimeFormatter DATE_TIME_INPUT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm");

    private final CompanyService companyService;
    private final FileStorageService fileStorageService;

    @InitBinder("company")
    public void configureCompanyBinding(WebDataBinder binder) {
        binder.setAllowedFields("name", "website", "description");
    }

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        List<Job> jobs = companyService.getMyJobs(principal.getName());
        long applicantCount = 0;
        long selectedCount = 0;
        for (Job job : jobs) {
            List<JobApplication> applicants = companyService.getApplicants(job.getId(), principal.getName());
            applicantCount += applicants.size();
            selectedCount += applicants.stream()
                    .filter(application -> application.getStatus() == ApplicationStatus.SELECTED)
                    .count();
        }

        Company company = companyService.getByEmail(principal.getName());
        model.addAttribute("jobCount", jobs.size());
        model.addAttribute("applicantCount", applicantCount);
        model.addAttribute("selectedCount", selectedCount);
        model.addAttribute("approved", company.isApproved());
        return "company/dashboard";
    }

    @GetMapping("/profile")
    public String profile(Principal principal, Model model) {
        Company company = companyService.getByEmail(principal.getName());
        model.addAttribute("company", company);
        model.addAttribute("approved", company.isApproved());
        return "company/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(
            @Valid @ModelAttribute("company") Company submittedProfile,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        Company existingProfile = companyService.getByEmail(principal.getName());
        model.addAttribute("approved", existingProfile.isApproved());
        if (bindingResult.hasErrors()) {
            return "company/profile";
        }

        try {
            companyService.updateProfile(principal.getName(), submittedProfile);
            redirectAttributes.addFlashAttribute("successMessage", "Your company profile has been updated.");
            return "redirect:/company/profile";
        } catch (BadRequestException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/company/profile";
        }
    }

    @GetMapping("/jobs")
    public String jobs(Principal principal, Model model) {
        Company company = companyService.getByEmail(principal.getName());
        model.addAttribute("jobs", companyService.getMyJobs(principal.getName()));
        model.addAttribute("approved", company.isApproved());
        return "company/jobs";
    }

    @GetMapping("/jobs/new")
    public String newJob(Principal principal, Model model, RedirectAttributes redirectAttributes) {
        Company company = companyService.getByEmail(principal.getName());
        if (!company.isApproved()) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage", "Your company must be approved by the TPO before posting jobs.");
            return "redirect:/company/dashboard";
        }
        model.addAttribute("jobForm", new JobForm());
        setJobFormModel(model, "/company/jobs", false, true);
        return "company/job-form";
    }

    @PostMapping("/jobs")
    public String createJob(
            @Valid @ModelAttribute("jobForm") JobForm jobForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        Company company = companyService.getByEmail(principal.getName());
        if (bindingResult.hasErrors()) {
            setJobFormModel(model, "/company/jobs", false, company.isApproved());
            return "company/job-form";
        }

        try {
            companyService.createJob(principal.getName(), jobForm);
            redirectAttributes.addFlashAttribute("successMessage", "Job posting created.");
            return "redirect:/company/jobs";
        } catch (BadRequestException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/company/dashboard";
        }
    }

    @GetMapping("/jobs/{id}/edit")
    public String editJob(
            @PathVariable Long id,
            Principal principal,
            Model model) {
        Job job = companyService.getOwnedJob(id, principal.getName());
        Company company = companyService.getByEmail(principal.getName());
        setJobFormModel(model, "/company/jobs/" + id, true, company.isApproved());
        model.addAttribute("jobForm", JobForm.from(job));
        return "company/job-form";
    }

    @PostMapping("/jobs/{id}")
    public String updateJob(
            @PathVariable Long id,
            @Valid @ModelAttribute("jobForm") JobForm jobForm,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        Company company = companyService.getByEmail(principal.getName());
        companyService.getOwnedJob(id, principal.getName());
        if (bindingResult.hasErrors()) {
            setJobFormModel(model, "/company/jobs/" + id, true, company.isApproved());
            return "company/job-form";
        }

        try {
            companyService.updateJob(id, principal.getName(), jobForm);
            redirectAttributes.addFlashAttribute("successMessage", "Job posting updated.");
            return "redirect:/company/jobs";
        } catch (BadRequestException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
            return "redirect:/company/jobs";
        }
    }

    @PostMapping("/jobs/{id}/delete")
    public String deleteJob(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        companyService.deleteJob(id, principal.getName());
        redirectAttributes.addFlashAttribute("successMessage", "Job posting deleted.");
        return "redirect:/company/jobs";
    }

    @GetMapping("/jobs/{id}/applicants")
    public String applicants(
            @PathVariable Long id,
            Principal principal,
            Model model) {
        List<JobApplication> applications = companyService.getApplicants(id, principal.getName());
        List<InterviewSchedule> schedules = companyService.getInterviewSchedules(id, principal.getName());
        Map<Long, InterviewSchedule> interviews = schedules.stream().collect(Collectors.toMap(
                schedule -> schedule.getApplication().getId(),
                schedule -> schedule,
                (first, second) -> first));
        Map<Long, String> interviewDateTimes = schedules.stream().collect(Collectors.toMap(
                schedule -> schedule.getApplication().getId(),
                schedule -> schedule.getDateTime() == null
                        ? ""
                        : schedule.getDateTime().format(DATE_TIME_INPUT_FORMAT),
                (first, second) -> first));
        model.addAttribute("job", companyService.getOwnedJob(id, principal.getName()));
        model.addAttribute("applications", applications);
        model.addAttribute("statuses", List.of(ApplicationStatus.values()));
        model.addAttribute("interviews", interviews);
        model.addAttribute("interviewDateTimes", interviewDateTimes);
        return "company/applicants";
    }

    @PostMapping("/applications/{id}/status")
    public String updateApplicationStatus(
            @PathVariable Long id,
            @RequestParam ApplicationStatus status,
            @RequestParam Long jobId,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        companyService.updateStatus(id, principal.getName(), status);
        redirectAttributes.addFlashAttribute("successMessage", "Application status updated.");
        return "redirect:/company/jobs/" + jobId + "/applicants";
    }

    @PostMapping("/applications/{id}/interview")
    public String scheduleInterview(
            @PathVariable Long id,
            @RequestParam Long jobId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime dateTime,
            @RequestParam String mode,
            @RequestParam(required = false) String link,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            companyService.scheduleInterview(id, principal.getName(), dateTime, mode, link);
            redirectAttributes.addFlashAttribute("successMessage", "Interview details saved.");
        } catch (BadRequestException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/company/jobs/" + jobId + "/applicants";
    }

    @GetMapping("/students/{studentId}/resume")
    public ResponseEntity<Resource> downloadResume(
            @PathVariable Long studentId,
            Principal principal) {
        String filename = companyService.getApplicantResumeFilename(studentId, principal.getName());
        Resource resume = fileStorageService.loadAsResource(filename);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(filename).build().toString())
                .body(resume);
    }

    private void setJobFormModel(Model model, String formAction, boolean editing, boolean approved) {
        model.addAttribute("formAction", formAction);
        model.addAttribute("editing", editing);
        model.addAttribute("approved", approved);
    }
}

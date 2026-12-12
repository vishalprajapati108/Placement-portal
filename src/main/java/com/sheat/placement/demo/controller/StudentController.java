package com.sheat.placement.demo.controller;

import com.sheat.placement.demo.dto.StudentProfileForm;
import com.sheat.placement.demo.entity.Job;
import com.sheat.placement.demo.entity.JobApplication;
import com.sheat.placement.demo.entity.StudentProfile;
import com.sheat.placement.demo.enums.ApplicationStatus;
import com.sheat.placement.demo.exception.BadRequestException;
import com.sheat.placement.demo.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/student")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    @GetMapping("/dashboard")
    public String dashboard(Principal principal, Model model) {
        List<JobApplication> applications = studentService.getMyApplications(principal.getName());
        model.addAttribute("totalApplied", applications.size());
        model.addAttribute("shortlisted", countByStatus(applications, ApplicationStatus.SHORTLISTED));
        model.addAttribute("selected", countByStatus(applications, ApplicationStatus.SELECTED));
        return "student/dashboard";
    }

    @GetMapping("/profile")
    public String profile(Principal principal, Model model) {
        StudentProfile profile = studentService.getByEmail(principal.getName());
        model.addAttribute("profile", profile);
        model.addAttribute("profileForm", StudentProfileForm.from(profile));
        return "student/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(
            @Valid @ModelAttribute("profileForm") StudentProfileForm form,
            BindingResult bindingResult,
            Principal principal,
            Model model,
            RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("profile", studentService.getByEmail(principal.getName()));
            return "student/profile";
        }

        studentService.updateProfile(principal.getName(), form);
        redirectAttributes.addFlashAttribute("successMessage", "Your profile has been updated.");
        return "redirect:/student/profile";
    }

    @PostMapping("/resume")
    public String uploadResume(
            @RequestParam("resume") MultipartFile resume,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            studentService.uploadResume(principal.getName(), resume);
            redirectAttributes.addFlashAttribute("successMessage", "Your resume has been uploaded.");
        } catch (BadRequestException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/student/profile";
    }

    @GetMapping("/jobs")
    public String jobs(Principal principal, Model model) {
        List<Job> jobs = studentService.getEligibleJobs(principal.getName());
        StudentProfile profile = studentService.getByEmail(principal.getName());
        Map<Long, Integer> skillMatches = jobs.stream().collect(Collectors.toMap(
                Job::getId,
                job -> studentService.calculateSkillMatch(profile.getSkills(), job.getRequiredSkills()),
                (first, second) -> first));
        model.addAttribute("jobs", jobs);
        model.addAttribute("skillMatches", skillMatches);
        return "student/jobs";
    }

    @GetMapping("/jobs/{id}")
    public String jobDetails(@PathVariable("id") Long jobId, Principal principal, Model model) {
        Job job = studentService.getJobById(jobId);
        StudentProfile profile = studentService.getByEmail(principal.getName());
        model.addAttribute("job", job);
        model.addAttribute("skillMatch",
                studentService.calculateSkillMatch(profile.getSkills(), job.getRequiredSkills()));
        return "student/job-detail";
    }

    @PostMapping("/jobs/{id}/apply")
    public String apply(
            @PathVariable("id") Long jobId,
            Principal principal,
            RedirectAttributes redirectAttributes) {
        try {
            studentService.apply(jobId, principal.getName());
            redirectAttributes.addFlashAttribute("successMessage", "Your application has been submitted.");
        } catch (BadRequestException exception) {
            redirectAttributes.addFlashAttribute("errorMessage", exception.getMessage());
        }
        return "redirect:/student/jobs/" + jobId;
    }

    @GetMapping("/applications")
    public String applications(Principal principal, Model model) {
        model.addAttribute("applications", studentService.getMyApplications(principal.getName()));
        return "student/applications";
    }

    private long countByStatus(List<JobApplication> applications, ApplicationStatus status) {
        return applications.stream().map(JobApplication::getStatus).filter(status::equals).count();
    }
}

package com.sheat.placement.demo.controller;

import com.sheat.placement.demo.repository.JobApplicationRepository;
import com.sheat.placement.demo.service.AdminService;
import com.sheat.placement.demo.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final ReportService reportService;

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        List<JobApplicationRepository.CompanyPlacementCount> companies =
                adminService.getCompanyWisePlacements();
        List<JobApplicationRepository.StatusApplicationCount> statuses =
                adminService.getStatusWiseApplications();

        model.addAttribute("stats", adminService.getStats());
        model.addAttribute("companyLabels", companies.stream()
                .map(JobApplicationRepository.CompanyPlacementCount::getCompanyName)
                .toList());
        model.addAttribute("companyCounts", companies.stream()
                .map(JobApplicationRepository.CompanyPlacementCount::getSelectedCount)
                .toList());
        model.addAttribute("statusLabels", statuses.stream()
                .map(status -> status.getStatus().name())
                .toList());
        model.addAttribute("statusCounts", statuses.stream()
                .map(JobApplicationRepository.StatusApplicationCount::getApplicationCount)
                .toList());
        return "admin/dashboard";
    }

    @GetMapping("/companies")
    public String companies(Model model) {
        model.addAttribute("companies", adminService.listCompanies());
        return "admin/companies";
    }

    @PostMapping("/companies/{id}/approve")
    public String approveCompany(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        adminService.approveCompany(id);
        redirectAttributes.addFlashAttribute("successMessage", "Company approved.");
        return "redirect:/admin/companies";
    }

    @PostMapping("/companies/{id}/reject")
    public String rejectCompany(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        adminService.rejectCompany(id);
        redirectAttributes.addFlashAttribute("successMessage", "Company approval removed.");
        return "redirect:/admin/companies";
    }

    @GetMapping("/students")
    public String students(Model model) {
        model.addAttribute("students", adminService.listStudents());
        return "admin/students";
    }

    @PostMapping("/students/{id}/verify")
    public String toggleStudentVerified(
            @PathVariable Long id,
            RedirectAttributes redirectAttributes) {
        boolean verified = adminService.toggleStudentVerified(id).isVerified();
        redirectAttributes.addFlashAttribute(
                "successMessage", verified ? "Student verified." : "Student verification removed.");
        return "redirect:/admin/students";
    }

    @GetMapping("/placements")
    public String placements(Model model) {
        model.addAttribute("placedStudents", adminService.getPlacedStudents());
        return "admin/placements";
    }

    @GetMapping("/reports/placed.pdf")
    public ResponseEntity<byte[]> downloadPlacedStudentsPdf() {
        byte[] report = reportService.generatePlacedStudentsPdf();
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("placed-students.pdf").build().toString())
                .body(report);
    }

    @GetMapping("/reports/placed.xlsx")
    public ResponseEntity<byte[]> downloadPlacedStudentsExcel() {
        byte[] report = reportService.generatePlacedStudentsExcel();
        MediaType excelMediaType = MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        return ResponseEntity.ok()
                .contentType(excelMediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename("placed-students.xlsx").build().toString())
                .body(report);
    }
}

package com.sheat.placement.demo.dto;

import com.sheat.placement.demo.entity.Job;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
public class JobForm {

    @NotBlank
    @Size(max = 255)
    private String title;

    @NotBlank
    @Size(max = 2000)
    private String description;

    @NotNull
    @DecimalMin("0.0")
    private Double packageLpa;

    @DecimalMin("0.0")
    @DecimalMax("10.0")
    private Double minCgpa;

    @NotBlank
    private String requiredSkills;

    @NotNull
    @Future
    private LocalDate lastDate;

    public static JobForm from(Job job) {
        JobForm form = new JobForm();
        form.setTitle(job.getTitle());
        form.setDescription(job.getDescription());
        form.setPackageLpa(job.getPackageLpa());
        form.setMinCgpa(job.getMinCgpa());
        form.setRequiredSkills(job.getRequiredSkills());
        form.setLastDate(job.getLastDate());
        return form;
    }
}

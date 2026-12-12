package com.sheat.placement.demo.dto;

import com.sheat.placement.demo.entity.StudentProfile;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class StudentProfileForm {

    @NotBlank
    private String name;

    private String enrollmentNo;

    private String branch;

    @DecimalMin("0.0")
    @DecimalMax("10.0")
    private Double cgpa;

    @NotNull
    @Min(0)
    private Integer backlogs = 0;

    private String skills;

    public static StudentProfileForm from(StudentProfile profile) {
        StudentProfileForm form = new StudentProfileForm();
        form.setName(profile.getName());
        form.setEnrollmentNo(profile.getEnrollmentNo());
        form.setBranch(profile.getBranch());
        form.setCgpa(profile.getCgpa());
        form.setBacklogs(profile.getBacklogs());
        form.setSkills(profile.getSkills());
        return form;
    }
}

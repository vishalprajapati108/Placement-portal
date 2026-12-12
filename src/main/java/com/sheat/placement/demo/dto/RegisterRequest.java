package com.sheat.placement.demo.dto;

import com.sheat.placement.demo.enums.Role;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class RegisterRequest {

    @NotBlank
    private String name;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    @Size(min = 6, message = "Password must be at least 6 characters.")
    private String password;

    @NotBlank
    private String confirmPassword;

    @NotNull
    private Role role;

    private String companyName;

    @AssertTrue(message = "Choose either Student or Company.")
    public boolean isAllowedRole() {
        return role == null || role == Role.STUDENT || role == Role.COMPANY;
    }

    @AssertTrue(message = "Company name is required for a company account.")
    public boolean isCompanyNameProvided() {
        return role != Role.COMPANY || (companyName != null && !companyName.isBlank());
    }

    @AssertTrue(message = "Passwords must match.")
    public boolean isPasswordConfirmed() {
        return password == null || confirmPassword == null || password.equals(confirmPassword);
    }
}

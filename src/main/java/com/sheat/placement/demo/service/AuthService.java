package com.sheat.placement.demo.service;

import com.sheat.placement.demo.dto.RegisterRequest;
import com.sheat.placement.demo.entity.Company;
import com.sheat.placement.demo.entity.StudentProfile;
import com.sheat.placement.demo.entity.User;
import com.sheat.placement.demo.enums.Role;
import com.sheat.placement.demo.repository.CompanyRepository;
import com.sheat.placement.demo.repository.StudentProfileRepository;
import com.sheat.placement.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final StudentProfileRepository studentProfileRepository;
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public boolean register(RegisterRequest request) {
        if (request.getRole() != Role.STUDENT && request.getRole() != Role.COMPANY) {
            throw new IllegalArgumentException("Only student and company accounts can be registered.");
        }

        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            return false;
        }

        User user = User.builder()
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .role(request.getRole())
                .enabled(true)
                .build();
        userRepository.save(user);

        if (request.getRole() == Role.STUDENT) {
            studentProfileRepository.save(StudentProfile.builder()
                    .user(user)
                    .name(request.getName().trim())
                    .build());
        } else {
            companyRepository.save(Company.builder()
                    .user(user)
                    .name(request.getCompanyName().trim())
                    .approved(false)
                    .build());
        }

        return true;
    }
}

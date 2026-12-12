package com.sheat.placement.demo.service;

import com.sheat.placement.demo.enums.ApplicationStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;

    public void sendStatusUpdate(
            String studentEmail,
            String studentName,
            String jobTitle,
            String companyName,
            ApplicationStatus status) {
        String body = "Hello " + studentName + ",\n\n"
                + "Your application for " + jobTitle + " at " + companyName
                + " has been updated to: " + status + ".\n\n"
                + "Please sign in to the SHEAT College Placement Portal for more details.";
        sendSafely(studentEmail, "Application status update", body);
    }

    public void sendInterviewInvite(
            String studentEmail,
            String studentName,
            String jobTitle,
            String companyName,
            LocalDateTime dateTime,
            String mode,
            String link) {
        String body = "Hello " + studentName + ",\n\n"
                + "You have been invited to an interview for " + jobTitle + " at " + companyName + ".\n"
                + "Date and time: " + dateTime + "\n"
                + "Mode: " + mode + "\n"
                + (link == null || link.isBlank() ? "" : "Link: " + link + "\n")
                + "\nPlease sign in to the SHEAT College Placement Portal for more details.";
        sendSafely(studentEmail, "Interview invitation", body);
    }

    private void sendSafely(String recipient, String subject, String body) {
        try {
            JavaMailSender mailSender = mailSenderProvider.getIfAvailable();
            if (mailSender == null) {
                log.warn("Email notification to {} was skipped because no JavaMailSender is configured.", recipient);
                return;
            }

            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(recipient);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception exception) {
            log.warn("Unable to send email notification to {}.", recipient, exception);
        }
    }
}

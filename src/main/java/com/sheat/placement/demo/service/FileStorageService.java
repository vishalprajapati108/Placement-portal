package com.sheat.placement.demo.service;

import com.sheat.placement.demo.exception.BadRequestException;
import com.sheat.placement.demo.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final long MAX_FILE_SIZE = 2L * 1024 * 1024;
    private static final byte[] PDF_SIGNATURE = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    private final Path uploadDirectory;

    public FileStorageService(@Value("${app.upload.dir}") String uploadDirectory) {
        this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a PDF resume to upload.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BadRequestException("Resume files must be no larger than 2 MB.");
        }

        String originalFilename = file.getOriginalFilename();
        if (originalFilename == null || !originalFilename.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf")) {
            throw new BadRequestException("Only PDF resumes are allowed.");
        }

        try (InputStream input = file.getInputStream()) {
            byte[] signature = input.readNBytes(PDF_SIGNATURE.length);
            if (!java.util.Arrays.equals(signature, PDF_SIGNATURE)) {
                throw new BadRequestException("The selected file is not a valid PDF resume.");
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read the uploaded resume.", exception);
        }

        String filename = UUID.randomUUID() + ".pdf";
        Path destination = uploadDirectory.resolve(filename).normalize();
        if (!destination.startsWith(uploadDirectory)) {
            throw new IllegalStateException("Generated resume path is outside the upload directory.");
        }

        try {
            Files.createDirectories(uploadDirectory);
            try (InputStream input = file.getInputStream()) {
                Files.copy(input, destination);
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to store the uploaded resume.", exception);
        }

        return filename;
    }

    public Resource loadAsResource(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new ResourceNotFoundException("Resume file not found.");
        }

        Path filePath = uploadDirectory.resolve(filename).normalize();
        if (!filePath.startsWith(uploadDirectory)) {
            throw new ResourceNotFoundException("Resume file not found.");
        }

        try {
            Resource resource = new UrlResource(filePath.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Unable to access the resume file.", exception);
        }

        throw new ResourceNotFoundException("Resume file not found.");
    }
}

package com.trekverse.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class AssignmentFileStorageService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("pdf", "doc", "docx");

    private final Path uploadDirectory =
            Paths.get("uploads", "assignments")
                    .toAbsolutePath()
                    .normalize();

    public AssignmentFileStorageService() {
        try {
            Files.createDirectories(uploadDirectory);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to create assignment upload directory", e);
        }
    }

    public StoredFile store(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "File size must not exceed 10 MB");
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null || originalName.isBlank()) {
            throw new IllegalArgumentException("Invalid file name");
        }

        String cleanName = Paths.get(originalName)
                .getFileName()
                .toString();

        int dot = cleanName.lastIndexOf('.');

        if (dot <= 0 || dot == cleanName.length() - 1) {
            throw new IllegalArgumentException("Invalid file extension");
        }

        String extension = cleanName.substring(dot + 1).toLowerCase();

        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new IllegalArgumentException(
                    "Only PDF, DOC and DOCX files are allowed");
        }

        String storedName = UUID.randomUUID() + "." + extension;
        Path destination = uploadDirectory.resolve(storedName).normalize();

        if (!destination.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException("Invalid file path");
        }

        try {
            Files.copy(file.getInputStream(), destination);

            return new StoredFile(
                    storedName,
                    cleanName,
                    file.getContentType(),
                    file.getSize()
            );

        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to save uploaded file", e);
        }
    }

    public Path load(String storedName) {

        if (storedName == null || storedName.isBlank()
                || storedName.contains("/")
                || storedName.contains("\\")
                || storedName.contains("..")) {
            throw new IllegalArgumentException("Invalid file name");
        }

        Path file = uploadDirectory.resolve(storedName).normalize();

        if (!file.startsWith(uploadDirectory) || !Files.exists(file)) {
            throw new IllegalArgumentException("Uploaded file not found");
        }

        return file;
    }

    public void delete(String storedName) {

        if (storedName == null || storedName.isBlank()) {
            return;
        }

        try {
            Files.deleteIfExists(load(storedName));
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Unable to delete previous uploaded file", e);
        }
    }

    public record StoredFile(
            String storedName,
            String originalName,
            String contentType,
            long size) {
    }
}
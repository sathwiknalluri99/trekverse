
package com.trekverse.service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.trekverse.entity.User;
import com.trekverse.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // CREATE: REGISTER A NEW USER
    @Transactional
    public User registerUser(
            String fullName,
            String email,
            String password,
            String role) {

        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("Full name is required.");
        }

        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required.");
        }

        if (password == null || password.isBlank()) {
            throw new IllegalArgumentException("Password is required.");
        }

        if (role == null || role.isBlank()) {
            throw new IllegalArgumentException("User role is required.");
        }

        String normalizedName = fullName.trim();
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        String normalizedRole = role.trim().toUpperCase(Locale.ROOT);

        if (normalizedName.length() > 100) {
            throw new IllegalArgumentException(
                    "Full name cannot exceed 100 characters.");
        }

        if (normalizedEmail.length() > 150) {
            throw new IllegalArgumentException(
                    "Email cannot exceed 150 characters.");
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException(
                    "Password cannot exceed 72 UTF-8 bytes.");
        }

        if (password.length() < 8) {
            throw new IllegalArgumentException(
                    "Password must contain at least 8 characters.");
        }

        if (!List.of("ADMIN", "FACULTY", "STUDENT")
                .contains(normalizedRole)) {

            throw new IllegalArgumentException("Invalid user role.");
        }

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException(
                    "Email already registered.");
        }

        User user = new User();

        user.setFullName(normalizedName);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(normalizedRole);
        user.setActive(true);

        return userRepository.save(user);
    }

    // READ: GET ALL USERS
    @Transactional(readOnly = true)
    public List<User> getAllUsers() {
        return userRepository.findAll();
    }

    // READ: GET USER BY ID
    @Transactional(readOnly = true)
    public User getUserById(Long id) {

        if (id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid user ID.");
        }

        return userRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "User not found with ID: " + id));
    }
}

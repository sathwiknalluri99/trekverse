
package com.trekverse.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.trekverse.entity.User;
import com.trekverse.service.UserService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    // REGISTRATION REQUEST
    public record RegisterUserRequest(

            @NotBlank(message = "Full name is required")
            @Size(max = 100, message = "Full name cannot exceed 100 characters")
            String fullName,

            @NotBlank(message = "Email is required")
            @Email(message = "Enter a valid email")
            @Size(max = 150, message = "Email cannot exceed 150 characters")
            String email,

            @NotBlank(message = "Password is required")
            @Size(min = 8, message = "Password must contain at least 8 characters")
            String password,

            @NotBlank(message = "Role is required")
            String role

    ) {
    }

    // USER RESPONSE
    public record UserResponse(
            Long userId,
            String fullName,
            String email,
            String role,
            Boolean active
    ) {
    }

    // ONLY ADMIN CAN REGISTER USERS
    @PostMapping("/register")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse registerUser(
            @Valid @RequestBody RegisterUserRequest request) {

        User user = userService.registerUser(
                request.fullName(),
                request.email(),
                request.password(),
                request.role()
        );

        return convertToResponse(user);
    }

    // ONLY ADMIN CAN VIEW ALL USERS
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponse> getAllUsers() {

        return userService.getAllUsers()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // ONLY ADMIN CAN VIEW A USER BY ID
    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public UserResponse getUserById(
            @PathVariable Long id) {

        User user = userService.getUserById(id);

        return convertToResponse(user);
    }

    // CONVERT ENTITY TO SAFE RESPONSE
    private UserResponse convertToResponse(User user) {

        return new UserResponse(
                user.getUserId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.getActive()
        );
    }
}

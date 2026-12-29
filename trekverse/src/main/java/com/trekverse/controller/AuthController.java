
package com.trekverse.controller;

import java.util.Locale;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;

import com.trekverse.dto.LoginRequest;
import com.trekverse.dto.LoginResponse;
import com.trekverse.entity.User;
import com.trekverse.repository.UserRepository;
import com.trekverse.repository.StudentRepository;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final UserRepository userRepository;
    private final StudentRepository studentRepository;

    public AuthController(
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository,
            UserRepository userRepository,
            StudentRepository studentRepository) {

        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.userRepository = userRepository;
        this.studentRepository = studentRepository;
    }

    // GET STUDENT ID FOR A USER
    private Long getStudentId(User user) {

        if (!"STUDENT".equalsIgnoreCase(user.getRole())) {
            return null;
        }

        return studentRepository.findByUserId(user.getUserId())
                .map(student -> student.getStudentId())
                .orElse(null);
    }

    // LOGIN
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {

        try {

            Authentication authentication =
                    authenticationManager.authenticate(
                            UsernamePasswordAuthenticationToken.unauthenticated(
                                    request.getEmail().trim(),
                                    request.getPassword()
                            )
                    );

            User user = userRepository.findByEmail(
                    request.getEmail().trim())
                    .orElseThrow();

            // Renew session ID after successful authentication.
            HttpSession existingSession = httpRequest.getSession(false);

            if (existingSession != null) {
                httpRequest.changeSessionId();
            }

            // Create authenticated security context.
            SecurityContext context =
                    SecurityContextHolder.createEmptyContext();

            context.setAuthentication(authentication);

            SecurityContextHolder.setContext(context);

            // Save security context into HTTP session.
            securityContextRepository.saveContext(
                    context,
                    httpRequest,
                    httpResponse
            );

            LoginResponse response = new LoginResponse(
                    user.getUserId(),
                    getStudentId(user),
                    user.getEmail(),
                    user.getFullName(),
                    user.getRole().toUpperCase(Locale.ROOT),
                    "Login successful"
            );

            return ResponseEntity.ok(response);

        } catch (org.springframework.security.core.AuthenticationException exception) {

            SecurityContextHolder.clearContext();

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "Invalid email or password, or account is inactive"
                    ));
        }
    }

    // RESTORE LOGIN SESSION AFTER PAGE REFRESH
    @GetMapping("/me")
    public ResponseEntity<?> getCurrentUser(
            Authentication authentication) {

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                "anonymousUser".equals(authentication.getPrincipal())) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Not logged in"));
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElse(null);

        if (user == null ||
                !Boolean.TRUE.equals(user.getActive())) {

            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of(
                            "message",
                            "User account is unavailable"
                    ));
        }

        LoginResponse response = new LoginResponse(
                user.getUserId(),
                getStudentId(user),
                user.getEmail(),
                user.getFullName(),
                user.getRole().toUpperCase(Locale.ROOT),
                "Session restored successfully"
        );

        return ResponseEntity.ok(response);
    }

    // LOGOUT
    @PostMapping("/logout")
    public ResponseEntity<?> logout(
            HttpServletRequest request) {

        HttpSession session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }

        SecurityContextHolder.clearContext();

        return ResponseEntity.ok(
                Map.of("message", "Logged out successfully")
        );
    }
}

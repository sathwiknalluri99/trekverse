
package com.trekverse.dto;

public class LoginResponse {

    private Long userId;
    private Long studentId;
    private String email;
    private String fullName;
    private String role;
    private String message;

    public LoginResponse(
            Long userId,
            Long studentId,
            String email,
            String fullName,
            String role,
            String message) {

        this.userId = userId;
        this.studentId = studentId;
        this.email = email;
        this.fullName = fullName;
        this.role = role;
        this.message = message;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getStudentId() {
        return studentId;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public String getRole() {
        return role;
    }

    public String getMessage() {
        return message;
    }
}

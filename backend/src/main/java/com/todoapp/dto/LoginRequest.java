package com.todoapp.dto;

/**
 * Request body for POST /api/login.
 * Lives in its own "dto" package since it's a transport object,
 * not an entity (it has no @Table/@Column mapping and is never persisted).
 */
public class LoginRequest {

    private String email;
    private String password;

    public LoginRequest() {
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }
}

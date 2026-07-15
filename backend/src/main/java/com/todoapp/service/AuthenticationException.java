package com.todoapp.service;

/** Thrown when email/password don't match any user. Maps to HTTP 401. */
public class AuthenticationException extends RuntimeException {
    public AuthenticationException(String message) {
        super(message);
    }
}

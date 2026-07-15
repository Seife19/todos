package com.todoapp.service;

/** Thrown when incoming data fails validation (e.g. blank title/description). */
public class ValidationException extends RuntimeException {
    public ValidationException(String message) {
        super(message);
    }
}

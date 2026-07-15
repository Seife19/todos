package com.todoapp.service;

/** Thrown when a requested Todo id does not exist. */
public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) {
        super(message);
    }
}

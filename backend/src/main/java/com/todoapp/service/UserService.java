package com.todoapp.service;

import com.todoapp.model.User;
import com.todoapp.repository.UserRepository;

public class UserService {

    private final UserRepository userRepository = new UserRepository();

    public User login(String email, String password) {
        if (email == null || email.trim().isEmpty()) {
            throw new ValidationException("Email is required");
        }
        if (password == null || password.trim().isEmpty()) {
            throw new ValidationException("Password is required");
        }

        User user = userRepository.findByEmail(email.trim());

        // NOTE: comparing plain-text passwords here for simplicity, matching the
        // scope of this assignment. In a real app, passwords must be hashed
        // (e.g. with BCrypt or a salted SHA-256 digest) both when a user is
        // created and when logging in - never store or compare raw passwords.
        if (user == null || !user.getPassword().equals(password)) {
            throw new AuthenticationException("Invalid email or password");
        }

        return user;
    }
}

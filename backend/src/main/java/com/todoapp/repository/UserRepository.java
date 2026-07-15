package com.todoapp.repository;

import com.todoapp.model.User;
import com.todoapp.orm.GenericRepository;

import java.util.List;

public class UserRepository extends GenericRepository<User> {

    public UserRepository() {
        super(User.class);
    }

    public User findByEmail(String email) {
        String sql = "SELECT * FROM users WHERE email = ?";
        List<User> users = executeQuery(sql, email);
        return users.isEmpty() ? null : users.get(0);
    }
}

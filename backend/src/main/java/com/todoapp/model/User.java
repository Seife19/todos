package com.todoapp.model;

import com.todoapp.orm.annotations.Column;
import com.todoapp.orm.annotations.Id;
import com.todoapp.orm.annotations.Table;

import java.sql.Timestamp;

@Table(name = "users")
public class User {

    @Id
    @Column(name = "id", generated = true)
    private Long id;

    @Column(name = "name")
    private String name;

    @Column(name = "email")
    private String email;

    @Column(name = "password")
    private String password;

    @Column(name = "created_date", generated = true)
    private Timestamp createdDate;

    @Column(name = "updated_date", generated = true)
    private Timestamp updatedDate;

    public User() {
        // required no-arg constructor for reflection-based instantiation
    }

    public User(String name, String email, String password) {
        this.name = name;
        this.email = email;
        this.password = password;
    }

    // ---- Getters & setters ----

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public Timestamp getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(Timestamp createdDate) {
        this.createdDate = createdDate;
    }

    public Timestamp getUpdatedDate() {
        return updatedDate;
    }

    public void setUpdatedDate(Timestamp updatedDate) {
        this.updatedDate = updatedDate;
    }
}

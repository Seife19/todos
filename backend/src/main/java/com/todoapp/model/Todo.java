package com.todoapp.model;

import com.todoapp.orm.annotations.Column;
import com.todoapp.orm.annotations.Id;
import com.todoapp.orm.annotations.Table;

import java.sql.Timestamp;

/**
 * Todo entity - mapped to the "todos" PostgreSQL table by the ORM layer.
 * This is a plain Java object; the ORM (see com.todoapp.orm) handles
 * translating instances of this class into SQL and back.
 */
@Table(name = "todos")
public class Todo {

    @Id
    @Column(name = "id", generated = true)
    private Long id;

    @Column(name = "title")
    private String title;

    @Column(name = "description")
    private String description;

    @Column(name = "completed")
    private boolean completed;

    @Column(name = "created_date", generated = true)
    private Timestamp createdDate;

    @Column(name = "updated_date", generated = true)
    private Timestamp updatedDate;

    public Todo() {
        // required no-arg constructor for reflection-based instantiation
    }

    public Todo(String title, String description) {
        this.title = title;
        this.description = description;
        this.completed = false;
    }

    // ---- Getters & setters ----

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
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

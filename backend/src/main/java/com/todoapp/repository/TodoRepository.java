package com.todoapp.repository;

import com.todoapp.model.Todo;
import com.todoapp.orm.GenericRepository;

import java.util.List;

/**
 * Concrete repository for Todo entities.
 * Inherits full CRUD (insert/findAll/findById/update/deleteById/deleteAll)
 * from GenericRepository, and adds a custom case-insensitive title search.
 */
public class TodoRepository extends GenericRepository<Todo> {

    public TodoRepository() {
        super(Todo.class);
    }

    /** Case-insensitive, partial-match search by title. */
    public List<Todo> searchByTitle(String keyword) {
        String sql = "SELECT * FROM todos WHERE LOWER(title) LIKE LOWER(?) ORDER BY created_date DESC";
        return executeQuery(sql, "%" + keyword + "%");
    }

    /** One page of case-insensitive title search results. */
    public List<Todo> searchByTitlePage(String keyword, int limit, int offset) {
        String sql = "SELECT * FROM todos WHERE LOWER(title) LIKE LOWER(?) ORDER BY created_date DESC LIMIT ? OFFSET ?";
        return executeQuery(sql, "%" + keyword + "%", limit, offset);
    }

    /** Total number of rows matching a title search - used to compute total pages. */
    public long searchCount(String keyword) {
        String sql = "SELECT COUNT(*) FROM todos WHERE LOWER(title) LIKE LOWER(?)";
        return executeCount(sql, "%" + keyword + "%");
    }
}

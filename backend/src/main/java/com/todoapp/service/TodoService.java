package com.todoapp.service;

import com.todoapp.dto.PageResponse;
import com.todoapp.model.Todo;
import com.todoapp.repository.TodoRepository;

import java.util.List;
import java.util.Optional;

/**
 * Business logic layer. Validates input and delegates persistence to TodoRepository.
 * Keeping validation here (not in the controller) means the rules are enforced
 * no matter how the endpoint is called.
 */
public class TodoService {

    private final TodoRepository todoRepository = new TodoRepository();

    public List<Todo> getAll() {
        return todoRepository.findAll();
    }

    /** Returns one page of todos, optionally filtered by a case-insensitive title search. */
    public PageResponse<Todo> getPage(int page, int size, String search) {
        int safePage = Math.max(page, 1);
        int safeSize = Math.min(Math.max(size, 1), 100); // clamp between 1 and 100 per page
        int offset = (safePage - 1) * safeSize;

        List<Todo> data;
        long totalItems;

        if (search != null && !search.isBlank()) {
            String keyword = search.trim();
            data = todoRepository.searchByTitlePage(keyword, safeSize, offset);
            totalItems = todoRepository.searchCount(keyword);
        } else {
            data = todoRepository.findPage(safeSize, offset);
            totalItems = todoRepository.count();
        }

        return new PageResponse<>(data, safePage, safeSize, totalItems);
    }

    public List<Todo> search(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return todoRepository.findAll();
        }
        return todoRepository.searchByTitle(keyword.trim());
    }

    public Todo getById(Long id) {
        return todoRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Todo with id " + id + " was not found"));
    }

    public Todo create(Todo todo) {
        validate(todo);
        todo.setId(null); // never trust a client-supplied id on create
        todo.setCompleted(false);
        return todoRepository.insert(todo);
    }

    public Todo update(Long id, Todo updates) {
        validate(updates);
        Todo existing = getById(id); // throws NotFoundException if missing

        existing.setTitle(updates.getTitle());
        existing.setDescription(updates.getDescription());
        existing.setCompleted(updates.isCompleted());

        return todoRepository.update(existing);
    }

    public Todo setCompleted(Long id, boolean completed) {
        Todo existing = getById(id);
        existing.setCompleted(completed);
        return todoRepository.update(existing);
    }

    public void deleteById(Long id) {
        boolean deleted = todoRepository.deleteById(id);
        if (!deleted) {
            throw new NotFoundException("Todo with id " + id + " was not found");
        }
    }

    public int deleteAll() {
        return todoRepository.deleteAll();
    }

    private void validate(Todo todo) {
        if (todo == null) {
            throw new ValidationException("Request body is missing");
        }
        if (todo.getTitle() == null || todo.getTitle().trim().isEmpty()) {
            throw new ValidationException("Title is required and cannot be empty");
        }
        if (todo.getDescription() == null || todo.getDescription().trim().isEmpty()) {
            throw new ValidationException("Description is required and cannot be empty");
        }
        if (todo.getTitle().length() > 255) {
            throw new ValidationException("Title cannot exceed 255 characters");
        }
    }
}

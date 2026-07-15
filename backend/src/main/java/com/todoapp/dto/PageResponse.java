package com.todoapp.dto;

import java.util.List;

/**
 * Generic "one page of results" envelope returned by paginated endpoints.
 * Wraps the actual data plus enough metadata for the frontend to render
 * page numbers / next-previous controls without a second request.
 */
public class PageResponse<T> {

    private List<T> data;
    private int page;
    private int size;
    private long totalItems;
    private int totalPages;

    public PageResponse() {
    }

    public PageResponse(List<T> data, int page, int size, long totalItems) {
        this.data = data;
        this.page = page;
        this.size = size;
        this.totalItems = totalItems;
        this.totalPages = size <= 0 ? 0 : (int) Math.ceil((double) totalItems / size);
    }

    public List<T> getData() {
        return data;
    }

    public void setData(List<T> data) {
        this.data = data;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public long getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(long totalItems) {
        this.totalItems = totalItems;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }
}

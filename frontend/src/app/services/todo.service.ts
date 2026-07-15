import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { PageResponse, Todo, TodoPayload } from '../models/todo.model';

@Injectable({ providedIn: 'root' })
export class TodoService {
  private readonly baseUrl = 'http://localhost:8080/api/todos';

  constructor(private http: HttpClient) {}

  /** Fetches one page of todos, optionally filtered by a title search term. */
  getPage(page: number, size: number, search: string): Observable<PageResponse<Todo>> {
    let url = `${this.baseUrl}?page=${page}&size=${size}`;
    if (search.trim()) {
      url += `&search=${encodeURIComponent(search.trim())}`;
    }
    return this.http.get<PageResponse<Todo>>(url).pipe(catchError(this.handleError));
  }

  create(payload: TodoPayload): Observable<Todo> {
    return this.http.post<Todo>(this.baseUrl, payload).pipe(catchError(this.handleError));
  }

  update(id: number, payload: TodoPayload): Observable<Todo> {
    return this.http.put<Todo>(`${this.baseUrl}/${id}`, payload).pipe(catchError(this.handleError));
  }

  setCompleted(id: number, completed: boolean): Observable<Todo> {
    return this.http
      .patch<Todo>(`${this.baseUrl}/${id}/complete`, { completed })
      .pipe(catchError(this.handleError));
  }

  deleteOne(id: number): Observable<{ message: string }> {
    return this.http.delete<{ message: string }>(`${this.baseUrl}/${id}`).pipe(catchError(this.handleError));
  }

  deleteAll(): Observable<{ message: string; count: number }> {
    return this.http
      .delete<{ message: string; count: number }>(this.baseUrl)
      .pipe(catchError(this.handleError));
  }

  private handleError(error: HttpErrorResponse) {
    let message = 'Something went wrong. Please try again.';

    if (error.status === 0) {
      message = 'Cannot reach the server. Is the backend running on port 8080?';
    } else if (error.error?.error) {
      message = error.error.error;
    } else if (error.status === 404) {
      message = 'That todo could not be found.';
    } else if (error.status >= 500) {
      message = 'Server error. Check the backend logs / database connection.';
    }

    return throwError(() => new Error(message));
  }
}

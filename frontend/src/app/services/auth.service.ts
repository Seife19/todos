import { Injectable } from '@angular/core';
import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Observable, catchError, throwError } from 'rxjs';
import { User } from '../models/user.model';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly baseUrl = 'http://localhost:8080/api/login';

  constructor(private http: HttpClient) {}

  login(email: string, password: string): Observable<User> {
    return this.http.post<User>(this.baseUrl, { email, password }).pipe(catchError(this.handleError));
  }

  private handleError(error: HttpErrorResponse) {
    let message = 'Something went wrong. Please try again.';

    if (error.status === 0) {
      message = 'Cannot reach the server. Is the backend running on port 8080?';
    } else if (error.status === 401) {
      message = error.error?.error ?? 'Invalid email or password';
    } else if (error.error?.error) {
      message = error.error.error;
    } else if (error.status >= 500) {
      message = 'Server error. Check the backend logs / database connection.';
    }

    return throwError(() => new Error(message));
  }
}

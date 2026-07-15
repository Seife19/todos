import { Component, EventEmitter, Output, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../services/auth.service';
import { User } from '../../models/user.model';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './login.component.html',
  styleUrl: './login.component.scss',
})
export class LoginComponent {
  private authService = inject(AuthService);

  @Output() loginSuccess = new EventEmitter<User>();

  email = '';
  password = '';
  errors = signal<{ email?: string; password?: string }>({});
  serverError = signal<string | null>(null);
  loading = signal(false);

  submit(): void {
    const errs: { email?: string; password?: string } = {};
    if (!this.email.trim()) errs.email = 'Email is required';
    if (!this.password.trim()) errs.password = 'Password is required';
    this.errors.set(errs);
    this.serverError.set(null);
    if (Object.keys(errs).length > 0) return;

    this.loading.set(true);
    this.authService.login(this.email.trim(), this.password).subscribe({
      next: (user) => {
        this.loading.set(false);
        this.loginSuccess.emit(user);
      },
      error: (err: Error) => {
        this.loading.set(false);
        this.serverError.set(err.message);
      },
    });
  }
}

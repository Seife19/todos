import { Component, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { TodoDashboardComponent } from './components/todo-dashboard/todo-dashboard.component';
import { LoginComponent } from './components/login/login.component';
import { User } from './models/user.model';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [CommonModule, TodoDashboardComponent, LoginComponent],
  template: `
    @if (currentUser(); as user) {
      <div class="session-bar">
        <span>Logged in as <strong>{{ user.name }}</strong> ({{ user.email }})</span>
        <button (click)="logout()">Log out</button>
      </div>
      <app-todo-dashboard></app-todo-dashboard>
    } @else {
      <app-login (loginSuccess)="onLoginSuccess($event)"></app-login>
    }
  `,
  styles: [`
    .session-bar {
      display: flex;
      align-items: center;
      justify-content: flex-end;
      gap: 14px;
      padding: 10px 24px;
      font-size: 13px;
      color: var(--color-text-muted, #6b7280);
      background: rgba(255, 255, 255, 0.6);
      border-bottom: 1px solid var(--color-border, #e5e7eb);
    }
    .session-bar button {
      border: 1.5px solid var(--color-border, #e5e7eb);
      background: white;
      padding: 6px 14px;
      border-radius: 8px;
      font-size: 12px;
      font-weight: 600;
      cursor: pointer;
      color: var(--color-text, #1f2937);
      transition: background 0.15s ease;
    }
    .session-bar button:hover {
      background: #f3f4f6;
    }
  `],
})
export class AppComponent {
  currentUser = signal<User | null>(null);

  onLoginSuccess(user: User): void {
    this.currentUser.set(user);
  }

  logout(): void {
    this.currentUser.set(null);
  }
}

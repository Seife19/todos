import { Component, inject } from '@angular/core';
import { CommonModule } from '@angular/common';
import { NotificationService } from '../../services/notification.service';

@Component({
  selector: 'app-toast',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="toast-stack">
      @for (toast of notifier.toasts(); track toast.id) {
        <div class="toast" [class]="toast.type">
          <span class="icon">
            @switch (toast.type) {
              @case ('success') { ✓ }
              @case ('error') { ✕ }
              @default { ℹ }
            }
          </span>
          <span class="msg">{{ toast.message }}</span>
          <button class="close" (click)="notifier.dismiss(toast.id)" aria-label="Dismiss">×</button>
        </div>
      }
    </div>
  `,
  styles: [`
    .toast-stack {
      position: fixed;
      top: 20px;
      right: 20px;
      z-index: 1000;
      display: flex;
      flex-direction: column;
      gap: 10px;
      max-width: 360px;
    }

    .toast {
      display: flex;
      align-items: center;
      gap: 10px;
      padding: 14px 16px;
      border-radius: var(--radius-md, 12px);
      box-shadow: 0 10px 30px rgba(17, 24, 39, 0.15);
      color: white;
      font-size: 14px;
      font-weight: 500;
      animation: fadeInUp 0.25s ease;
    }

    .toast.success { background: linear-gradient(135deg, #10b981, #059669); }
    .toast.error { background: linear-gradient(135deg, #ef4444, #dc2626); }
    .toast.info { background: linear-gradient(135deg, #6366f1, #4f46e5); }

    .icon {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      width: 20px;
      height: 20px;
      border-radius: 50%;
      background: rgba(255, 255, 255, 0.25);
      flex-shrink: 0;
      font-size: 12px;
    }

    .msg {
      flex: 1;
      line-height: 1.4;
    }

    .close {
      background: transparent;
      border: none;
      color: white;
      opacity: 0.8;
      font-size: 18px;
      cursor: pointer;
      line-height: 1;
      padding: 0 2px;
    }

    .close:hover { opacity: 1; }
  `],
})
export class ToastComponent {
  notifier = inject(NotificationService);
}

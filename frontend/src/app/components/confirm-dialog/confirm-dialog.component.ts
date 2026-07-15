import { Component, EventEmitter, Input, Output } from '@angular/core';
import { CommonModule } from '@angular/common';

@Component({
  selector: 'app-confirm-dialog',
  standalone: true,
  imports: [CommonModule],
  template: `
    @if (open) {
      <div class="overlay" (click)="onCancel()">
        <div class="dialog" (click)="$event.stopPropagation()">
          <div class="icon-wrap">⚠</div>
          <h3>{{ title }}</h3>
          <p>{{ message }}</p>
          <div class="actions">
            <button class="btn ghost" (click)="onCancel()">Cancel</button>
            <button class="btn danger" (click)="onConfirm()">{{ confirmLabel }}</button>
          </div>
        </div>
      </div>
    }
  `,
  styles: [`
    .overlay {
      position: fixed;
      inset: 0;
      background: rgba(17, 24, 39, 0.45);
      backdrop-filter: blur(2px);
      display: flex;
      align-items: center;
      justify-content: center;
      z-index: 1100;
      animation: fadeIn 0.15s ease;
    }

    .dialog {
      background: white;
      border-radius: var(--radius-lg, 18px);
      padding: 28px;
      width: 90%;
      max-width: 380px;
      text-align: center;
      box-shadow: 0 25px 60px rgba(0, 0, 0, 0.25);
      animation: fadeInUp 0.2s ease;
    }

    .icon-wrap {
      width: 52px;
      height: 52px;
      margin: 0 auto 14px;
      border-radius: 50%;
      background: #fef2f2;
      color: #ef4444;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 22px;
    }

    h3 {
      margin: 0 0 8px;
      font-size: 18px;
      color: var(--color-text, #1f2937);
    }

    p {
      margin: 0 0 22px;
      color: var(--color-text-muted, #6b7280);
      font-size: 14px;
      line-height: 1.5;
    }

    .actions {
      display: flex;
      gap: 10px;
      justify-content: center;
    }

    .btn {
      flex: 1;
      padding: 10px 16px;
      border-radius: 10px;
      border: none;
      font-weight: 600;
      font-size: 14px;
      cursor: pointer;
      transition: transform 0.15s ease, box-shadow 0.15s ease, background 0.15s ease;
    }

    .btn:hover { transform: translateY(-1px); }

    .btn.ghost {
      background: #f3f4f6;
      color: #374151;
    }
    .btn.ghost:hover { background: #e5e7eb; }

    .btn.danger {
      background: linear-gradient(135deg, #ef4444, #dc2626);
      color: white;
    }
    .btn.danger:hover { box-shadow: 0 8px 20px rgba(239, 68, 68, 0.35); }
  `],
})
export class ConfirmDialogComponent {
  @Input() open = false;
  @Input() title = 'Are you sure?';
  @Input() message = 'This action cannot be undone.';
  @Input() confirmLabel = 'Delete';

  @Output() confirmed = new EventEmitter<void>();
  @Output() cancelled = new EventEmitter<void>();

  onConfirm(): void {
    this.confirmed.emit();
  }

  onCancel(): void {
    this.cancelled.emit();
  }
}

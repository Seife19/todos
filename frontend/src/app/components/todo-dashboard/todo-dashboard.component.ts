import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Todo } from '../../models/todo.model';
import { TodoService } from '../../services/todo.service';
import { NotificationService } from '../../services/notification.service';
import { ConfirmDialogComponent } from '../confirm-dialog/confirm-dialog.component';
import { ToastComponent } from '../toast/toast.component';

type SortField = 'id' | 'title' | 'status';
type SortDir = 'asc' | 'desc';

@Component({
  selector: 'app-todo-dashboard',
  standalone: true,
  imports: [CommonModule, FormsModule, ConfirmDialogComponent, ToastComponent],
  templateUrl: './todo-dashboard.component.html',
  styleUrl: './todo-dashboard.component.scss',
})
export class TodoDashboardComponent implements OnInit {
  private todoService = inject(TodoService);
  private notifier = inject(NotificationService);
  private searchDebounceHandle: ReturnType<typeof setTimeout> | null = null;

  // ----- pagination state (server-driven) -----
  pageData = signal<Todo[]>([]);
  currentPage = signal(1);
  pageSize = signal(5);
  totalItems = signal(0);
  totalPages = signal(0);
  loading = signal(false);

  searchTerm = signal('');

  sortField = signal<SortField>('id');
  sortDir = signal<SortDir>('desc');

  // add-form state
  newTitle = '';
  newDescription = '';
  formErrors = signal<{ title?: string; description?: string }>({});
  creating = signal(false);

  // edit state
  editingId = signal<number | null>(null);
  editTitle = '';
  editDescription = '';
  editErrors = signal<{ title?: string; description?: string }>({});
  savingEdit = signal(false);

  // confirm dialog state
  confirmOpen = signal(false);
  confirmMode = signal<'one' | 'all' | null>(null);
  pendingDeleteId: number | null = null;

  // sorts only the currently-loaded page (sorting server-side across pages is out of scope here)
  visibleTodos = computed(() => {
    const field = this.sortField();
    const dir = this.sortDir() === 'asc' ? 1 : -1;
    return [...this.pageData()].sort((a, b) => {
      let cmp = 0;
      if (field === 'id') cmp = (a.id ?? 0) - (b.id ?? 0);
      else if (field === 'title') cmp = a.title.localeCompare(b.title);
      else cmp = Number(a.completed) - Number(b.completed);
      return cmp * dir;
    });
  });

  pageNumbers = computed(() => {
    const total = this.totalPages();
    return Array.from({ length: total }, (_, i) => i + 1);
  });

  ngOnInit(): void {
    this.loadPage();
  }

  // ------------------------------------------------------------------
  // Load current page from the server
  // ------------------------------------------------------------------

  loadPage(): void {
    this.loading.set(true);
    this.todoService.getPage(this.currentPage(), this.pageSize(), this.searchTerm()).subscribe({
      next: (result) => {
        this.pageData.set(result.data);
        this.totalItems.set(result.totalItems);
        this.totalPages.set(result.totalPages);
        // if we deleted the last item on a page, step back a page automatically
        if (result.data.length === 0 && result.page > 1 && result.totalItems > 0) {
          this.currentPage.set(result.page - 1);
          this.loadPage();
          return;
        }
        this.loading.set(false);
      },
      error: (err: Error) => {
        this.loading.set(false);
        this.notifier.error(err.message);
      },
    });
  }

  onSearchChange(value: string): void {
    this.searchTerm.set(value);
    this.currentPage.set(1); // reset to page 1 whenever the search term changes

    if (this.searchDebounceHandle) {
      clearTimeout(this.searchDebounceHandle);
    }
    this.searchDebounceHandle = setTimeout(() => this.loadPage(), 300);
  }

  clearSearch(): void {
    this.onSearchChange('');
  }

  // ------------------------------------------------------------------
  // Pagination controls
  // ------------------------------------------------------------------

  goToPage(page: number): void {
    if (page < 1 || page > this.totalPages() || page === this.currentPage()) return;
    this.currentPage.set(page);
    this.loadPage();
  }

  nextPage(): void {
    this.goToPage(this.currentPage() + 1);
  }

  prevPage(): void {
    this.goToPage(this.currentPage() - 1);
  }

  changePageSize(size: number): void {
    this.pageSize.set(size);
    this.currentPage.set(1);
    this.loadPage();
  }

  // ------------------------------------------------------------------
  // Create
  // ------------------------------------------------------------------

  addTodo(): void {
    const errors: { title?: string; description?: string } = {};
    if (!this.newTitle.trim()) errors.title = 'Title is required';
    if (!this.newDescription.trim()) errors.description = 'Description is required';
    this.formErrors.set(errors);
    if (Object.keys(errors).length > 0) return;

    this.creating.set(true);
    this.todoService
      .create({ title: this.newTitle.trim(), description: this.newDescription.trim(), completed: false })
      .subscribe({
        next: () => {
          this.newTitle = '';
          this.newDescription = '';
          this.formErrors.set({});
          this.creating.set(false);
          this.notifier.success('Todo created successfully');
          this.currentPage.set(1); // new todo is newest, so jump to page 1 to see it
          this.loadPage();
        },
        error: (err: Error) => {
          this.creating.set(false);
          this.notifier.error(err.message);
        },
      });
  }

  // ------------------------------------------------------------------
  // Complete toggle (the "Select" checkbox)
  // ------------------------------------------------------------------

  toggleComplete(todo: Todo): void {
    if (todo.id == null) return;
    const nextState = !todo.completed;

    // optimistic UI update on the current page
    this.pageData.update((list) => list.map((t) => (t.id === todo.id ? { ...t, completed: nextState } : t)));

    this.todoService.setCompleted(todo.id, nextState).subscribe({
      error: (err: Error) => {
        this.pageData.update((list) => list.map((t) => (t.id === todo.id ? { ...t, completed: !nextState } : t)));
        this.notifier.error(err.message);
      },
    });
  }

  // ------------------------------------------------------------------
  // Edit (double-click row)
  // ------------------------------------------------------------------

  startEdit(todo: Todo): void {
    if (todo.id == null) return;
    this.editingId.set(todo.id);
    this.editTitle = todo.title;
    this.editDescription = todo.description;
    this.editErrors.set({});
  }

  cancelEdit(): void {
    this.editingId.set(null);
    this.editErrors.set({});
  }

  saveEdit(todo: Todo): void {
    if (todo.id == null) return;

    const errors: { title?: string; description?: string } = {};
    if (!this.editTitle.trim()) errors.title = 'Title is required';
    if (!this.editDescription.trim()) errors.description = 'Description is required';
    this.editErrors.set(errors);
    if (Object.keys(errors).length > 0) return;

    this.savingEdit.set(true);
    this.todoService
      .update(todo.id, {
        title: this.editTitle.trim(),
        description: this.editDescription.trim(),
        completed: todo.completed,
      })
      .subscribe({
        next: (updated) => {
          this.pageData.update((list) => list.map((t) => (t.id === updated.id ? updated : t)));
          this.savingEdit.set(false);
          this.editingId.set(null);
          this.notifier.success('Todo updated successfully');
        },
        error: (err: Error) => {
          this.savingEdit.set(false);
          this.notifier.error(err.message);
        },
      });
  }

  // ------------------------------------------------------------------
  // Delete single
  // ------------------------------------------------------------------

  askDeleteOne(id: number | undefined): void {
    if (id == null) return;
    this.pendingDeleteId = id;
    this.confirmMode.set('one');
    this.confirmOpen.set(true);
  }

  // ------------------------------------------------------------------
  // Delete all
  // ------------------------------------------------------------------

  askDeleteAll(): void {
    if (this.totalItems() === 0) return;
    this.confirmMode.set('all');
    this.confirmOpen.set(true);
  }

  onConfirmDelete(): void {
    const mode = this.confirmMode();
    this.confirmOpen.set(false);

    if (mode === 'one' && this.pendingDeleteId != null) {
      const id = this.pendingDeleteId;
      this.todoService.deleteOne(id).subscribe({
        next: () => {
          this.notifier.success('Todo deleted');
          this.loadPage();
        },
        error: (err: Error) => this.notifier.error(err.message),
      });
    } else if (mode === 'all') {
      this.todoService.deleteAll().subscribe({
        next: (res) => {
          this.notifier.success(res.message ?? 'All todos deleted');
          this.currentPage.set(1);
          this.loadPage();
        },
        error: (err: Error) => this.notifier.error(err.message),
      });
    }

    this.pendingDeleteId = null;
    this.confirmMode.set(null);
  }

  onCancelDelete(): void {
    this.confirmOpen.set(false);
    this.pendingDeleteId = null;
    this.confirmMode.set(null);
  }

  confirmDialogMessage(): string {
    return this.confirmMode() === 'all'
      ? `This will permanently delete all ${this.totalItems()} todo(s) from the database.`
      : 'This todo will be permanently deleted from the database.';
  }

  // ------------------------------------------------------------------
  // Sorting (current page only)
  // ------------------------------------------------------------------

  sortBy(field: SortField): void {
    if (this.sortField() === field) {
      this.sortDir.set(this.sortDir() === 'asc' ? 'desc' : 'asc');
    } else {
      this.sortField.set(field);
      this.sortDir.set('asc');
    }
  }

  sortIcon(field: SortField): string {
    if (this.sortField() !== field) return '↕';
    return this.sortDir() === 'asc' ? '↑' : '↓';
  }

  trackById(_index: number, todo: Todo): number {
    return todo.id ?? _index;
  }
}

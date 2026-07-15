# Testing Report — Todo App

## How this report was produced

This sandbox environment has no network access, so I could not `npm install`,
`mvn package`, or spin up a live PostgreSQL instance here to run the suite
end-to-end automatically. What I *did* do:

- Full static/manual code review of every backend class (ORM, service, controller)
  and every frontend file, line by line, tracing each request/response path and
  every SQL statement the ORM generates.
- Verified the ORM's generated SQL (INSERT/UPDATE/SELECT/DELETE) column-by-column
  against the `Todo` entity's annotations and the `schema.sql` table definition.
- Verified the Angular component logic (state updates, optimistic UI, error paths)
  against each backend endpoint's actual response shape.

**You still need to run the steps below once on your machine** (Postgres +
`mvn package` + `npm install`) to get a live pass/fail, since a design being
correct on paper doesn't rule out a local environment issue (wrong Postgres
password, a missing JDK, etc). The sections below tell you exactly how to
verify each requirement and what the expected result is.

---

## 1. Create Todo Test
**How:** Fill in Title + Description in the UI and click "Add Todo", or use Postman request `4. Create Todo (valid)`.
**Expected:** `201 Created`, response body contains the new todo with a generated `id`, `completed: false`, `createdDate`/`updatedDate` populated. Row appears at the top of the table instantly, success toast shown.
**Traced path:** `TodoController.handleCreate` → `TodoService.create` (validates, forces `completed=false`, clears any client-sent id) → `TodoRepository.insert` (inherited) → `INSERT INTO todos (title, description, completed) VALUES (?,?,?) RETURNING *`.

## 2. Read Todo Test
**How:** Load the dashboard, or `GET /api/todos` in Postman.
**Expected:** `200 OK` with a JSON array of all todos, newest first.
**Traced path:** `TodoController.handleGetAll` → `TodoService.getAll` → `GenericRepository.findAll()` → `SELECT * FROM todos ORDER BY created_date DESC`.

## 3. Update Todo Test
**How:** Double-click a row, change title/description, click ✓ (save). Or Postman `6. Update Todo`.
**Expected:** `200 OK`, row updates in place, `updatedDate` changes, success toast. Title-only or description-only blank should be rejected (see Validation Test).
**Traced path:** `handleUpdate` → `TodoService.update` (validates, loads existing row, applies changes) → `GenericRepository.update()` → `UPDATE todos SET title=?, description=?, completed=?, updated_date=NOW() WHERE id=? RETURNING *`.

## 4. Delete Single Todo Test
**How:** Click the 🗑 icon on a row → confirm in the dialog. Or Postman `8. Delete One Todo`.
**Expected:** Confirmation dialog appears first; on confirm, `200 OK`, row disappears from the table immediately, success toast. Deleting a non-existent id returns `404`.
**Traced path:** `handleDeleteOne` → `TodoService.deleteById` → `GenericRepository.deleteById` → `DELETE FROM todos WHERE id=?`; throws `NotFoundException` (→ 404) if 0 rows affected.

## 5. Delete All Todo Test
**How:** Click "🗑 Delete All" → confirm. Or Postman `9. Delete All Todos`.
**Expected:** Confirmation dialog first; on confirm, table empties, `200 OK` with a count of deleted rows, success toast.
**Traced path:** `handleDeleteAll` → `TodoService.deleteAll` → `GenericRepository.deleteAll` → `DELETE FROM todos`.

## 6. Search Todo Test
**How:** Type in the search box. Try mixed case (e.g. `RePoRt`) and a partial word.
**Expected:** Table filters instantly on every keystroke, case-insensitively, matching anywhere in the title. Clearing the box restores the full list.
**Implementation:** Client-side filter (`visibleTodos` computed signal, `.toLowerCase().includes(term)`) for true real-time feel; the backend also exposes `GET /api/todos?search=` (`LOWER(title) LIKE LOWER('%term%')`) for the same case-insensitive matching if you want to test it directly in Postman (`2. Search Todos by Title`).

## 7. Checkbox Completion Test
**How:** Click the checkbox in the "Select" column on any row.
**Expected:** Checking it → title/description get a strikethrough + faded style, Status badge switches to "Completed" (green), and the change is persisted (`PATCH /api/todos/{id}/complete`). Refreshing the page keeps the state. Unchecking reverts to "Pending" (amber badge), normal text.
**Traced path:** `toggleComplete()` optimistically flips the UI, then calls `TodoService.setCompleted` → `handleSetCompleted` → `TodoService.setCompleted` → `GenericRepository.update()`. On any HTTP failure the UI reverts and an error toast is shown.

## 8. Database Persistence Test
**How:** Create/edit/complete a few todos, then restart the backend process (`Ctrl+C`, run again) — do **not** touch the database.
**Expected:** All data is still there after restart, because it lives in PostgreSQL, not in memory. You can also verify directly with `psql -d todoapp -c "SELECT * FROM todos;"`.

## 9. ORM Mapping Test
**How:** Insert a row via the UI, then inspect it with `psql`. Compare column values to what you entered.
**Expected:** Every Java field maps to the matching PostgreSQL column exactly:
`id↔id`, `title↔title`, `description↔description`, `completed↔completed`, `createdDate↔created_date`, `updatedDate↔updated_date`.
No manual SQL was written for this mapping — `GenericRepository` builds it via reflection off the `@Table`/`@Column`/`@Id` annotations on `Todo.java`.

## 10. Validation Test
**How:** Try submitting the Add form with an empty title, empty description, or both. Try the same in edit mode. Try Postman `5. Create Todo (invalid - blank title)`.
**Expected:**
- **Frontend:** inline red error text under the offending field; the HTTP request is never sent.
- **Backend (defense in depth):** if a request bypasses the UI (e.g. via Postman) with a blank/whitespace-only title or description, `TodoService.validate()` throws `ValidationException` → controller returns `400 Bad Request` with a JSON `{ "error": "..." }` message. Title over 255 characters is also rejected.

## 11. UI Test
**Checklist:**
- [ ] Loading spinner shows while the initial fetch is in flight
- [ ] Empty state message shows when there are zero todos (and a different message when a search has zero matches)
- [ ] Table is horizontally scrollable on narrow viewports; add-form stacks vertically on mobile (`max-width: 640px` breakpoint)
- [ ] Hover effects on table rows, buttons, and the search box
- [ ] Toast notifications appear top-right for every success/error and auto-dismiss after 4s
- [ ] Confirm dialogs block interaction with the page behind them (overlay) and can be cancelled

---

## Error handling coverage

| Scenario | Backend behavior | Frontend behavior |
|---|---|---|
| PostgreSQL unreachable at startup | Process exits with a clear `[DatabaseConfig] FAILED TO CONNECT` message and the JDBC error | N/A (backend never starts) |
| PostgreSQL drops mid-request | `SQLException` wrapped as `OrmException` → `500` with message | Toast: "Server error. Check the backend logs / database connection." |
| Blank title/description | `ValidationException` → `400` | Toast with the exact validation message; inline field errors before any request is sent |
| Unknown todo id | `NotFoundException` → `404` | Toast: "That todo could not be found." |
| Malformed JSON body | Caught in `TodoController.readBody` → `400` | Toast with server error message |
| Backend not running at all | N/A | `HttpErrorResponse.status === 0` → toast: "Cannot reach the server. Is the backend running on port 8080?" |
| Unmapped route | `404 Route not found: {method} {path}` | Toast with server error message |

## Known limitations / things to double check locally

- The ORM's `findAll()` / default ordering assumes a `created_date` column exists — true for `Todo`, but if you add a second entity later without that column you'll need to override `findAll()` for it.
- CORS is currently wide open (`Access-Control-Allow-Origin: *`) for local development convenience; tighten this to your actual frontend origin before any real deployment.
- No authentication/authorization layer — out of scope for this assignment but worth knowing before exposing the API beyond localhost.

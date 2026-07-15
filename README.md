# Todo App — Java 25 (custom ORM) + PostgreSQL + Angular

A full-stack todo list app built strictly with: **PostgreSQL, Java 25, Angular, Postman, VS Code**.
No Spring Boot, no Spring Data, no Hibernate, no JPA — the backend uses a small
hand-written ORM layer (`backend/src/main/java/com/todoapp/orm`) built on plain JDBC + reflection,
and a raw `com.sun.net.httpserver.HttpServer` (built into the JDK) for the REST API.

## Project structure

```
todo-app/
├── backend/                 Java 25 REST API (custom ORM + JDBC + PostgreSQL)
│   ├── pom.xml
│   ├── .vscode/              VS Code run configuration
│   └── src/main/java/com/todoapp/
│       ├── Main.java                  entry point, starts HttpServer
│       ├── config/DatabaseConfig.java JDBC connection + table bootstrap
│       ├── orm/                       the ORM engine (annotations + GenericRepository)
│       ├── model/Todo.java            entity mapped via @Table/@Column/@Id
│       ├── repository/TodoRepository.java
│       ├── service/TodoService.java   validation + business logic
│       └── controller/TodoController.java  REST routes (GET/POST/PUT/PATCH/DELETE)
├── database/
│   └── schema.sql            run this once against PostgreSQL
├── frontend/                 Angular 17 standalone app
│   └── src/app/
│       ├── models/todo.model.ts
│       ├── services/todo.service.ts, notification.service.ts
│       └── components/todo-dashboard, confirm-dialog, toast
├── postman/
│   └── Todo-App.postman_collection.json
└── TESTING_REPORT.md
```

## 1. Set up PostgreSQL

```bash
# create the database
createdb todoapp

# load the schema (creates the todos table + sample rows)
psql -U postgres -d todoapp -f database/schema.sql
```

The backend also auto-creates the `todos` table on startup if it's missing, so
step 2 above is optional — but running it gives you seed data to test with immediately.

By default the backend connects with:
| Env var | Default |
|---|---|
| `DB_HOST` | `localhost` |
| `DB_PORT` | `5432` |
| `DB_NAME` | `todoapp` |
| `DB_USER` | `postgres` |
| `DB_PASSWORD` | `postgres` |

Override any of these as environment variables (or edit `backend/.vscode/launch.json`) to match your local Postgres setup.

## 2. Run the backend (Java 25)

Open `backend/` in VS Code (Java Extension Pack recommended), then either:

**Option A — VS Code Run/Debug**
Press `F5` (uses `.vscode/launch.json`, already wired to `com.todoapp.Main`).

**Option B — command line**
```bash
cd backend
mvn clean package
java -jar target/todo-backend.jar
```

You should see:
```
[DatabaseConfig] Connected to PostgreSQL at jdbc:postgresql://localhost:5432/todoapp
[DatabaseConfig] 'todos' table is ready.
Todo backend running at: http://localhost:8080
```

## 3. Run the frontend (Angular)

```bash
cd frontend
npm install
npm start
```

Open **http://localhost:4200**. The Angular dev server proxies nothing special —
`TodoService` calls the backend directly at `http://localhost:8080/api/todos`, and the
backend sends permissive CORS headers so this works out of the box.

## 4. Test the API with Postman

Import `postman/Todo-App.postman_collection.json` into Postman. It contains a
request for every endpoint, including deliberate failure cases (invalid body, missing id)
so you can see the error-handling paths too.

## API reference

| Method | Path | Description |
|---|---|---|
| GET | `/api/todos` | list all todos |
| GET | `/api/todos?search=keyword` | case-insensitive title search |
| GET | `/api/todos/{id}` | get one todo |
| POST | `/api/todos` | create (`title`, `description` required) |
| PUT | `/api/todos/{id}` | update title/description/completed |
| PATCH | `/api/todos/{id}/complete` | toggle completion only (`{ "completed": true }`) |
| DELETE | `/api/todos/{id}` | delete one |
| DELETE | `/api/todos` | delete all |

## How the ORM works

`com.todoapp.orm.GenericRepository<T>` is a small generic engine that:
1. Reads `@Table` / `@Column` / `@Id` annotations off your entity class via reflection.
2. Builds `INSERT ... RETURNING *`, `UPDATE ... RETURNING *`, `SELECT *`, and `DELETE`
   statements automatically — you never write raw SQL for basic CRUD.
3. Maps `ResultSet` rows back into Java objects field-by-field.

`TodoRepository extends GenericRepository<Todo>` gets full CRUD for free and adds one
custom method (`searchByTitle`) for the case-insensitive search feature.

## Features implemented

- ✅ Create todo (title + description, validated both client- and server-side)
- ✅ List todos in a sortable table (ID / Title / Status columns are clickable)
- ✅ Real-time, case-insensitive search by title (client-side filter, instant)
- ✅ Checkbox per row — checking it marks the todo **Completed** (title/description
  get a strikethrough + faded style) and persists `completed` to PostgreSQL; unchecking
  reverts it to **Pending**
- ✅ Double-click a row to enter inline edit mode; save/cancel buttons appear
- ✅ Delete single todo (with confirmation dialog)
- ✅ Delete all todos (with confirmation dialog)
- ✅ Toast notifications for success/error on every action
- ✅ Loading spinner while fetching, empty state, responsive layout down to mobile widths
- ✅ Centralized error handling on both backend (typed exceptions → JSON error + status code)
  and frontend (`TodoService` translates HTTP errors into readable messages)

See `TESTING_REPORT.md` for the full test plan and how to execute it.
"# todos" 

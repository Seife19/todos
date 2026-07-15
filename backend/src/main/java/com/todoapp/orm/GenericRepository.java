package com.todoapp.orm;

import com.todoapp.config.DatabaseConfig;
import com.todoapp.orm.annotations.Column;
import com.todoapp.orm.annotations.Id;
import com.todoapp.orm.annotations.Table;

import java.lang.reflect.Field;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * GenericRepository<T> is the heart of our hand-written ORM.
 *
 * It uses Java reflection + the annotations in com.todoapp.orm.annotations
 * to automatically:
 *   - translate a Java object into an INSERT / UPDATE statement
 *   - translate a PostgreSQL ResultSet row back into a Java object
 *   - provide generic findAll / findById / save / deleteById / deleteAll
 *
 * No Hibernate, no JPA, no Spring Data - just JDBC + reflection.
 * Concrete repositories (e.g. TodoRepository) extend this class and get
 * full CRUD "for free", while still being able to add custom queries.
 */
public class GenericRepository<T> {

    private final Class<T> entityClass;
    private final String tableName;
    private final Field idField;
    private final String idColumnName;
    private final List<Field> insertableColumns = new ArrayList<>();
    private final List<Field> allMappedColumns = new ArrayList<>();

    public GenericRepository(Class<T> entityClass) {
        this.entityClass = entityClass;

        Table tableAnnotation = entityClass.getAnnotation(Table.class);
        if (tableAnnotation == null) {
            throw new OrmException("Entity " + entityClass.getName() + " is missing @Table annotation");
        }
        this.tableName = tableAnnotation.name();

        Field foundIdField = null;
        String foundIdColumn = null;

        for (Field field : entityClass.getDeclaredFields()) {
            Column columnAnnotation = field.getAnnotation(Column.class);
            if (columnAnnotation == null) {
                continue; // skip fields that aren't mapped columns
            }
            field.setAccessible(true);
            allMappedColumns.add(field);

            if (field.isAnnotationPresent(Id.class)) {
                foundIdField = field;
                foundIdColumn = columnAnnotation.name();
            } else if (!columnAnnotation.generated()) {
                insertableColumns.add(field);
            }
        }

        if (foundIdField == null) {
            throw new OrmException("Entity " + entityClass.getName() + " has no @Id field");
        }

        this.idField = foundIdField;
        this.idColumnName = foundIdColumn;
    }

    // ------------------------------------------------------------------
    // CREATE
    // ------------------------------------------------------------------

    /** Inserts a new row and returns the entity with its generated id populated. */
    public T insert(T entity) {
        String columns = String.join(", ", columnNames(insertableColumns));
        String placeholders = String.join(", ", insertableColumns.stream().map(f -> "?").toArray(String[]::new));
        String sql = "INSERT INTO " + tableName + " (" + columns + ") VALUES (" + placeholders + ") RETURNING *";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            bindParameters(stmt, entity, insertableColumns);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            throw new OrmException("Insert into " + tableName + " did not return a row");
        } catch (SQLException e) {
            throw new OrmException("Failed to insert into " + tableName + ": " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------
    // READ
    // ------------------------------------------------------------------

    public List<T> findAll() {
        String sql = "SELECT * FROM " + tableName + " ORDER BY created_date DESC";
        return executeQuery(sql);
    }

    /** Returns one "page" of rows, ordered newest-first - the SQL equivalent of client-side pagination. */
    public List<T> findPage(int limit, int offset) {
        String sql = "SELECT * FROM " + tableName + " ORDER BY created_date DESC LIMIT ? OFFSET ?";
        return executeQuery(sql, limit, offset);
    }

    /** Total row count in the table - used to compute how many pages exist. */
    public long count() {
        return executeCount("SELECT COUNT(*) FROM " + tableName);
    }

    /** Runs a scalar COUNT(*) query and returns the number. */
    protected long executeCount(String sql, Object... params) {
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0;
            }
        } catch (SQLException e) {
            throw new OrmException("Count query failed against " + tableName + ": " + e.getMessage(), e);
        }
    }

    public Optional<T> findById(Long id) {
        String sql = "SELECT * FROM " + tableName + " WHERE " + idColumnName + " = ?";
        List<T> results = executeQuery(sql, id);
        return results.isEmpty() ? Optional.empty() : Optional.of(results.get(0));
    }

    /** Runs an arbitrary SELECT and maps every row to an entity of type T. */
    public List<T> executeQuery(String sql, Object... params) {
        List<T> results = new ArrayList<>();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            for (int i = 0; i < params.length; i++) {
                stmt.setObject(i + 1, params[i]);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
            return results;
        } catch (SQLException e) {
            throw new OrmException("Query failed against " + tableName + ": " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------
    // UPDATE
    // ------------------------------------------------------------------

    public T update(T entity) {
        Object id = getFieldValue(entity, idField);
        if (id == null) {
            throw new OrmException("Cannot update " + tableName + " row without an id");
        }

        StringBuilder setClause = new StringBuilder();
        for (int i = 0; i < insertableColumns.size(); i++) {
            Column col = insertableColumns.get(i).getAnnotation(Column.class);
            setClause.append(col.name()).append(" = ?");
            if (i < insertableColumns.size() - 1) {
                setClause.append(", ");
            }
        }

        String sql = "UPDATE " + tableName + " SET " + setClause +
                ", updated_date = NOW() WHERE " + idColumnName + " = ? RETURNING *";

        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            int paramIndex = bindParameters(stmt, entity, insertableColumns);
            stmt.setObject(paramIndex, id);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
            throw new OrmException("No row found in " + tableName + " with id " + id);
        } catch (SQLException e) {
            throw new OrmException("Failed to update " + tableName + ": " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------
    // DELETE
    // ------------------------------------------------------------------

    /** Returns true if a row was deleted. */
    public boolean deleteById(Long id) {
        String sql = "DELETE FROM " + tableName + " WHERE " + idColumnName + " = ?";
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setObject(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new OrmException("Failed to delete from " + tableName + ": " + e.getMessage(), e);
        }
    }

    /** Deletes every row in the table. Returns the number of rows removed. */
    public int deleteAll() {
        String sql = "DELETE FROM " + tableName;
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            return stmt.executeUpdate();
        } catch (SQLException e) {
            throw new OrmException("Failed to delete all rows from " + tableName + ": " + e.getMessage(), e);
        }
    }

    // ------------------------------------------------------------------
    // Reflection helpers (the "translator" part of the ORM)
    // ------------------------------------------------------------------

    private String[] columnNames(List<Field> fields) {
        return fields.stream()
                .map(f -> f.getAnnotation(Column.class).name())
                .toArray(String[]::new);
    }

    /** Binds entity field values onto a PreparedStatement, in the order of `fields`. Returns next free param index. */
    private int bindParameters(PreparedStatement stmt, T entity, List<Field> fields) throws SQLException {
        int index = 1;
        for (Field field : fields) {
            Object value = getFieldValue(entity, field);
            stmt.setObject(index++, value);
        }
        return index;
    }

    /** Reflectively builds a new entity instance and populates it from the current ResultSet row. */
    private T mapRow(ResultSet rs) {
        try {
            T instance = entityClass.getDeclaredConstructor().newInstance();
            for (Field field : allMappedColumns) {
                Column col = field.getAnnotation(Column.class);
                Object value = readColumnValue(rs, col.name(), field.getType());
                field.set(instance, value);
            }
            return instance;
        } catch (Exception e) {
            throw new OrmException("Failed to map row to " + entityClass.getSimpleName() + ": " + e.getMessage(), e);
        }
    }

    private Object readColumnValue(ResultSet rs, String columnName, Class<?> fieldType) throws SQLException {
        if (fieldType == Long.class || fieldType == long.class) {
            long v = rs.getLong(columnName);
            return rs.wasNull() ? null : v;
        } else if (fieldType == Boolean.class || fieldType == boolean.class) {
            return rs.getBoolean(columnName);
        } else if (fieldType == Timestamp.class) {
            return rs.getTimestamp(columnName);
        } else if (fieldType == String.class) {
            return rs.getString(columnName);
        } else {
            return rs.getObject(columnName);
        }
    }

    private Object getFieldValue(T entity, Field field) {
        try {
            return field.get(entity);
        } catch (IllegalAccessException e) {
            throw new OrmException("Cannot read field " + field.getName(), e);
        }
    }
}

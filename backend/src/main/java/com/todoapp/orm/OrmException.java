package com.todoapp.orm;

/**
 * Thrown when the ORM layer fails to map a Java object to/from
 * a PostgreSQL row (reflection errors, SQL errors, etc).
 */
public class OrmException extends RuntimeException {
    public OrmException(String message) {
        super(message);
    }

    public OrmException(String message, Throwable cause) {
        super(message, cause);
    }
}

package com.gsms.exception;

import java.sql.SQLException;

/** Wraps an SQLException (or I/O problem with the database) so upper layers never see JDBC types. */
public class DataAccessException extends GsmsException {

    public DataAccessException(String message) {
        super(message);
    }

    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }

    private String sqlMessage() {
        return getCause() instanceof SQLException && getCause().getMessage() != null
                ? getCause().getMessage() : "";
    }

    /** True when SQLite rejected the row because of a UNIQUE constraint or unique index. */
    public boolean isUniqueViolation() {
        return sqlMessage().contains("UNIQUE constraint failed");
    }

    public boolean isForeignKeyViolation() {
        return sqlMessage().contains("FOREIGN KEY constraint failed");
    }

    public boolean isCheckViolation() {
        return sqlMessage().contains("CHECK constraint failed");
    }
}

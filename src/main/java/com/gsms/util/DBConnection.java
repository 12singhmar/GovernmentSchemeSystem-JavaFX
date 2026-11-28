package com.gsms.util;

import com.gsms.exception.DataAccessException;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Hands out JDBC connections to the SQLite file named by db.path in config.properties.
 * Every connection gets PRAGMA foreign_keys = ON, because SQLite ignores FOREIGN KEY
 * constraints unless it is switched on per connection.
 *
 * Callers own the connection and close it with try-with-resources:
 *   try (Connection con = DBConnection.getConnection()) { ... }
 */
public final class DBConnection {

    private DBConnection() {
    }

    public static Path getDatabasePath() {
        return Path.of(ConfigLoader.get("db.path", "data/gsms.db")).toAbsolutePath();
    }

    public static Connection getConnection() throws DataAccessException {
        try {
            Connection con = DriverManager.getConnection("jdbc:sqlite:" + getDatabasePath());
            try (Statement st = con.createStatement()) {
                st.execute("PRAGMA foreign_keys = ON");
                st.execute("PRAGMA busy_timeout = 5000");
            }
            return con;
        } catch (SQLException e) {
            throw new DataAccessException("Cannot open database at " + getDatabasePath(), e);
        }
    }
}

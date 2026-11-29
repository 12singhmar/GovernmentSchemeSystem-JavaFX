package com.gsms.util;

import com.gsms.exception.DataAccessException;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

// Opens connections to the SQLite database file set in config.properties (db.path).
public class DBConnection {

    public static Path getDatabasePath() {
        return Path.of(ConfigLoader.get("db.path", "data/gsms.db")).toAbsolutePath();
    }

    public static Connection getConnection() throws DataAccessException {
        try {
            Connection con = DriverManager.getConnection("jdbc:sqlite:" + getDatabasePath());
            try (Statement st = con.createStatement()) {
                // SQLite only checks foreign keys if we switch it on for each connection
                st.execute("PRAGMA foreign_keys = ON");
                st.execute("PRAGMA busy_timeout = 5000");
            }
            return con;
        } catch (SQLException e) {
            throw new DataAccessException("Cannot open database at " + getDatabasePath(), e);
        }
    }

    // Starts a transaction. Nothing is saved until commit() is called.
    public static Connection begin() throws DataAccessException {
        Connection con = getConnection();
        try {
            con.setAutoCommit(false);
        } catch (SQLException e) {
            throw new DataAccessException("Cannot start transaction", e);
        }
        return con;
    }

    // Saves everything done on this connection, then closes it.
    public static void commit(Connection con) throws DataAccessException {
        try {
            con.commit();
            con.close();
        } catch (SQLException e) {
            throw new DataAccessException("Cannot commit transaction", e);
        }
    }

    // Undoes everything done on this connection since begin(), then closes it.
    public static void rollback(Connection con) {
        try {
            con.rollback();
            con.close();
        } catch (SQLException e) {
            // nothing more we can do; the connection is being thrown away
        }
    }
}

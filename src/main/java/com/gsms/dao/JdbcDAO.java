package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.util.DBConnection;
import com.gsms.util.LoggerUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.logging.Logger;

// Small helpers that every DAO class uses.
public class JdbcDAO {

    private static final Logger LOG = LoggerUtil.getLogger(JdbcDAO.class);

    // Creates the statement and fills the ? placeholders in order.
    protected PreparedStatement prepare(Connection con, String sql, Object... values) throws SQLException {
        PreparedStatement ps = con.prepareStatement(sql);
        for (int i = 0; i < values.length; i++) {
            Object value = values[i];
            if (value instanceof Boolean) {
                ps.setString(i + 1, (Boolean) value ? "Y" : "N");   // flags are stored as 'Y' / 'N'
            } else if (value instanceof LocalDate || value instanceof Enum) {
                ps.setString(i + 1, value.toString());
            } else {
                ps.setObject(i + 1, value);
            }
        }
        return ps;
    }

    // INSERT, UPDATE or DELETE on the caller's connection. Returns the number of rows changed.
    protected int execute(Connection con, String sql, Object... values) throws DataAccessException {
        try (PreparedStatement ps = prepare(con, sql, values)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw error(e);
        }
    }

    // Same, but opens and closes its own connection.
    protected int execute(String sql, Object... values) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            return execute(con, sql, values);
        } catch (SQLException e) {
            throw error(e);
        }
    }

    // Id that SQLite gave to the row we just inserted on this connection.
    protected int lastInsertId(Connection con) throws DataAccessException {
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw error(e);
        }
    }

    // For "SELECT COUNT(*) ..." queries.
    protected int count(String sql, Object... values) throws DataAccessException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw error(e);
        }
    }

    protected int count(Connection con, String sql, Object... values) throws DataAccessException {
        try (PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw error(e);
        }
    }

    // SQLite keeps dates as text like "2026-11-29".
    protected static LocalDate date(ResultSet rs, String column) throws SQLException {
        String text = rs.getString(column);
        if (text == null || text.isBlank()) {
            return null;
        }
        return LocalDate.parse(text.substring(0, 10));
    }

    protected static boolean yes(ResultSet rs, String column) throws SQLException {
        return "Y".equals(rs.getString(column));
    }

    protected static Integer intOrNull(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        if (rs.wasNull()) {
            return null;
        }
        return value;
    }

    protected static Double doubleOrNull(ResultSet rs, String column) throws SQLException {
        double value = rs.getDouble(column);
        if (rs.wasNull()) {
            return null;
        }
        return value;
    }

    protected DataAccessException error(SQLException e) {
        LOG.warning("SQL failed: " + e.getMessage());
        return new DataAccessException("Database error: " + e.getMessage(), e);
    }
}

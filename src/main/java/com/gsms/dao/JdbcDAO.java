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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Shared JDBC plumbing for every DAO: PreparedStatement binding, ResultSet mapping and
 * SQLException wrapping. Each helper comes in two forms:
 *  - without a Connection: opens and closes its own (auto-commit), for single statements;
 *  - with a Connection: uses the caller's, so several DAO calls can share one transaction.
 */
public abstract class JdbcDAO {

    protected static final Logger LOG = LoggerUtil.getLogger(JdbcDAO.class);

    /** Turns the current ResultSet row into an object. */
    @FunctionalInterface
    public interface RowMapper<R> {
        R map(ResultSet rs) throws SQLException;
    }

    // ------------------------------------------------------------------ queries

    protected <R> List<R> query(String sql, RowMapper<R> mapper, Object... params) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            return query(con, sql, mapper, params);
        } catch (SQLException e) {
            throw wrap(e, sql);
        }
    }

    protected <R> List<R> query(Connection con, String sql, RowMapper<R> mapper, Object... params)
            throws DataAccessException {
        List<R> rows = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(mapper.map(rs));
                }
            }
            return rows;
        } catch (SQLException e) {
            throw wrap(e, sql);
        }
    }

    protected <R> Optional<R> queryOne(String sql, RowMapper<R> mapper, Object... params) throws DataAccessException {
        List<R> rows = query(sql, mapper, params);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    protected <R> Optional<R> queryOne(Connection con, String sql, RowMapper<R> mapper, Object... params)
            throws DataAccessException {
        List<R> rows = query(con, sql, mapper, params);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    protected int count(String sql, Object... params) throws DataAccessException {
        return queryOne(sql, rs -> rs.getInt(1), params).orElse(0);
    }

    protected int count(Connection con, String sql, Object... params) throws DataAccessException {
        return queryOne(con, sql, rs -> rs.getInt(1), params).orElse(0);
    }

    // ------------------------------------------------------------------ updates

    /** INSERT / UPDATE / DELETE. @return rows affected */
    protected int update(String sql, Object... params) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            return update(con, sql, params);
        } catch (SQLException e) {
            throw wrap(e, sql);
        }
    }

    protected int update(Connection con, String sql, Object... params) throws DataAccessException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw wrap(e, sql);
        }
    }

    /** INSERT and return the new row id (SQLite's last_insert_rowid on the same connection). */
    protected int insert(Connection con, String sql, Object... params) throws DataAccessException {
        update(con, sql, params);
        try (Statement st = con.createStatement();
             ResultSet rs = st.executeQuery("SELECT last_insert_rowid()")) {
            rs.next();
            return rs.getInt(1);
        } catch (SQLException e) {
            throw wrap(e, sql);
        }
    }

    protected int insert(String sql, Object... params) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            return insert(con, sql, params);
        } catch (SQLException e) {
            throw wrap(e, sql);
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Java values to SQLite values: LocalDate to 'yyyy-MM-dd', boolean to 'Y'/'N', enum to its name. */
    protected static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            if (p instanceof LocalDate) {
                ps.setString(i + 1, p.toString());
            } else if (p instanceof Boolean) {
                ps.setString(i + 1, (Boolean) p ? "Y" : "N");
            } else if (p instanceof Enum<?>) {
                ps.setString(i + 1, ((Enum<?>) p).name());
            } else {
                ps.setObject(i + 1, p);
            }
        }
    }

    protected static LocalDate date(ResultSet rs, String column) throws SQLException {
        String s = rs.getString(column);
        return s == null || s.isBlank() ? null : LocalDate.parse(s.substring(0, 10));
    }

    protected static Integer intOrNull(ResultSet rs, String column) throws SQLException {
        int v = rs.getInt(column);
        return rs.wasNull() ? null : v;
    }

    protected static Double doubleOrNull(ResultSet rs, String column) throws SQLException {
        double v = rs.getDouble(column);
        return rs.wasNull() ? null : v;
    }

    protected static boolean yes(ResultSet rs, String column) throws SQLException {
        return "Y".equals(rs.getString(column));
    }

    protected static DataAccessException wrap(SQLException e, String sql) {
        LOG.log(Level.WARNING, "SQL failed: " + sql.replaceAll("\\s+", " ") + " -> " + e.getMessage());
        return new DataAccessException("Database error: " + e.getMessage(), e);
    }
}

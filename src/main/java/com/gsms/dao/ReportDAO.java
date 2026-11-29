package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.ApplicationStatus;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Summary queries for the admin's Reports and Overview pages.
public class ReportDAO extends JdbcDAO {

    // Result of a report: the column names, then one list of text values per row.
    public static class Rows {
        public List<String> headers = new ArrayList<>();
        public List<List<String>> data = new ArrayList<>();
    }

    public Rows run(String sql, Object... values) throws DataAccessException {
        Rows rows = new Rows();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            ResultSetMetaData meta = rs.getMetaData();
            int columns = meta.getColumnCount();
            for (int i = 1; i <= columns; i++) {
                rows.headers.add(meta.getColumnLabel(i));
            }
            while (rs.next()) {
                List<String> row = new ArrayList<>();
                for (int i = 1; i <= columns; i++) {
                    String value = rs.getString(i);
                    row.add(value == null ? "" : value);
                }
                rows.data.add(row);
            }
        } catch (SQLException e) {
            throw error(e);
        }
        return rows;
    }

    // Number of applications in each status, in the order the statuses are declared.
    public Map<ApplicationStatus, Integer> statusCounts() throws DataAccessException {
        Map<ApplicationStatus, Integer> counts = new LinkedHashMap<>();
        for (ApplicationStatus s : ApplicationStatus.values()) {
            counts.put(s, 0);
        }
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, "SELECT status, COUNT(*) FROM application GROUP BY status");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                counts.put(ApplicationStatus.valueOf(rs.getString(1)), rs.getInt(2));
            }
        } catch (SQLException e) {
            throw error(e);
        }
        return counts;
    }

    public double totalDisbursed() throws DataAccessException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, "SELECT IFNULL(SUM(amount), 0) FROM fund_disbursement");
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getDouble(1);
        } catch (SQLException e) {
            throw error(e);
        }
    }

    // The table name always comes from our own code, never from the user.
    public int countRows(String table) throws DataAccessException {
        return count("SELECT COUNT(*) FROM " + table);
    }
}

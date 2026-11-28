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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Read-only aggregate queries for the Reports screen. Results come back as plain rows of text. */
public class ReportDAO extends JdbcDAO {

    /** Column names from the SELECT, then one list of text cells per row. */
    public static final class Rows {
        public final List<String> headers = new ArrayList<>();
        public final List<List<String>> data = new ArrayList<>();
    }

    public Rows run(String sql, Object... params) throws DataAccessException {
        Rows rows = new Rows();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                ResultSetMetaData meta = rs.getMetaData();
                for (int i = 1; i <= meta.getColumnCount(); i++) {
                    rows.headers.add(meta.getColumnLabel(i));
                }
                while (rs.next()) {
                    List<String> row = new ArrayList<>();
                    for (int i = 1; i <= meta.getColumnCount(); i++) {
                        String v = rs.getString(i);
                        row.add(v == null ? "" : v);
                    }
                    rows.data.add(row);
                }
            }
            return rows;
        } catch (SQLException e) {
            throw wrap(e, sql);
        }
    }

    public Map<ApplicationStatus, Integer> statusCounts() throws DataAccessException {
        Map<ApplicationStatus, Integer> counts = new EnumMap<>(ApplicationStatus.class);
        for (ApplicationStatus s : ApplicationStatus.values()) {
            counts.put(s, 0);
        }
        for (Object[] r : query("SELECT status, COUNT(*) FROM application GROUP BY status",
                rs -> new Object[]{rs.getString(1), rs.getInt(2)})) {
            counts.put(ApplicationStatus.valueOf((String) r[0]), (Integer) r[1]);
        }
        return counts;
    }

    public double totalDisbursed() throws DataAccessException {
        return queryOne("SELECT IFNULL(SUM(amount), 0) FROM fund_disbursement", rs -> rs.getDouble(1)).orElse(0.0);
    }

    public int countRows(String table) throws DataAccessException {
        // table names come from code, never from user input
        return count("SELECT COUNT(*) FROM " + table);
    }
}

package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.AuditEntry;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// The Oracle version used a trigger for this. Here the services call log() for every status change.
public class AuditDAO extends JdbcDAO {

    private List<AuditEntry> list(String sql, Object... values) throws DataAccessException {
        List<AuditEntry> entries = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                AuditEntry e = new AuditEntry();
                e.setId(rs.getInt("audit_id"));
                e.setApplicationId(rs.getInt("application_id"));
                e.setOldStatus(rs.getString("old_status"));
                e.setNewStatus(rs.getString("new_status"));
                e.setChangedBy(rs.getString("changed_by"));
                e.setChangeDate(rs.getString("change_date"));
                e.setNote(rs.getString("note"));
                entries.add(e);
            }
        } catch (SQLException e) {
            throw error(e);
        }
        return entries;
    }

    public void log(Connection con, AuditEntry e) throws DataAccessException {
        execute(con, "INSERT INTO application_audit_log (application_id, old_status, new_status, changed_by, note)"
                + " VALUES (?, ?, ?, ?, ?)", e.getApplicationId(), e.getOldStatus(), e.getNewStatus(),
                e.getChangedBy(), e.getNote());
    }

    public List<AuditEntry> findByApplication(int applicationId) throws DataAccessException {
        return list("SELECT * FROM application_audit_log WHERE application_id = ? ORDER BY change_date, audit_id",
                applicationId);
    }

    // Newest first. The filter matches the username, either status, or an exact application id.
    public List<AuditEntry> search(String filter, int limit) throws DataAccessException {
        String f = filter == null ? "" : filter.trim();
        if (f.isEmpty()) {
            return list("SELECT * FROM application_audit_log ORDER BY change_date DESC, audit_id DESC LIMIT ?", limit);
        }
        String like = "%" + f + "%";
        return list("SELECT * FROM application_audit_log WHERE changed_by LIKE ? OR new_status LIKE ?"
                        + " OR old_status LIKE ? OR CAST(application_id AS TEXT) = ?"
                        + " ORDER BY change_date DESC, audit_id DESC LIMIT ?",
                like, like, like, f, limit);
    }
}

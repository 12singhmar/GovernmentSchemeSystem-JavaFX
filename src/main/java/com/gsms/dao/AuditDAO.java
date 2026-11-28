package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.AuditEntry;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Replaces the Oracle trigger trg_application_audit: services call log() inside each status change. */
public class AuditDAO extends JdbcDAO {

    private static AuditEntry map(ResultSet rs) throws SQLException {
        AuditEntry e = new AuditEntry();
        e.setId(rs.getInt("audit_id"));
        e.setApplicationId(rs.getInt("application_id"));
        e.setOldStatus(rs.getString("old_status"));
        e.setNewStatus(rs.getString("new_status"));
        e.setChangedBy(rs.getString("changed_by"));
        e.setChangeDate(rs.getString("change_date"));
        e.setNote(rs.getString("note"));
        return e;
    }

    public void log(Connection con, AuditEntry e) throws DataAccessException {
        update(con, "INSERT INTO application_audit_log (application_id, old_status, new_status, changed_by, note)"
                + " VALUES (?, ?, ?, ?, ?)", e.getApplicationId(), e.getOldStatus(), e.getNewStatus(),
                e.getChangedBy(), e.getNote());
    }

    public List<AuditEntry> findByApplication(int applicationId) throws DataAccessException {
        return query("SELECT * FROM application_audit_log WHERE application_id = ? ORDER BY change_date, audit_id",
                AuditDAO::map, applicationId);
    }

    /** Newest first. Filter matches the user, either status, or an exact application id. */
    public List<AuditEntry> search(String filter, int limit) throws DataAccessException {
        String f = filter == null ? "" : filter.trim();
        if (f.isEmpty()) {
            return query("SELECT * FROM application_audit_log ORDER BY change_date DESC, audit_id DESC LIMIT ?",
                    AuditDAO::map, limit);
        }
        String like = "%" + f + "%";
        return query("SELECT * FROM application_audit_log WHERE changed_by LIKE ? OR new_status LIKE ?"
                        + " OR old_status LIKE ? OR CAST(application_id AS TEXT) = ?"
                        + " ORDER BY change_date DESC, audit_id DESC LIMIT ?",
                AuditDAO::map, like, like, like, f, limit);
    }
}

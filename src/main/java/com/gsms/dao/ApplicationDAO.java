package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.Application;
import com.gsms.model.ApplicationStatus;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ApplicationDAO extends JdbcDAO {

    private static final String SELECT =
            "SELECT a.*, c.full_name, s.scheme_name, s.department_id AS scheme_department_id, o.officer_name"
            + " FROM application a"
            + " JOIN citizen c ON c.citizen_id = a.citizen_id"
            + " JOIN scheme s ON s.scheme_id = a.scheme_id"
            + " LEFT JOIN officer o ON o.officer_id = a.officer_id";

    private Application map(ResultSet rs) throws SQLException {
        Application a = new Application();
        a.setId(rs.getInt("application_id"));
        a.setCitizenId(rs.getInt("citizen_id"));
        a.setCitizenName(rs.getString("full_name"));
        a.setSchemeId(rs.getInt("scheme_id"));
        a.setSchemeName(rs.getString("scheme_name"));
        a.setSchemeDepartmentId(rs.getInt("scheme_department_id"));
        a.setOfficerId(intOrNull(rs, "officer_id"));
        a.setOfficerName(rs.getString("officer_name"));
        a.setApplyDate(date(rs, "apply_date"));
        a.setStatus(ApplicationStatus.valueOf(rs.getString("status")));
        a.setPriorityScore(rs.getDouble("priority_score"));
        a.setBenefitAmount(doubleOrNull(rs, "benefit_amount"));
        a.setDecisionDate(date(rs, "decision_date"));
        a.setRejectionReason(rs.getString("rejection_reason"));
        a.setRemarks(rs.getString("remarks"));
        return a;
    }

    private List<Application> list(String sql, Object... values) throws DataAccessException {
        List<Application> apps = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                apps.add(map(rs));
            }
        } catch (SQLException e) {
            throw error(e);
        }
        return apps;
    }

    // Returns null if there is no such application.
    public Application findById(Connection con, int id) throws DataAccessException {
        try (PreparedStatement ps = prepare(con, SELECT + " WHERE a.application_id = ?", id);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw error(e);
        }
    }

    public Application findById(int id) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            return findById(con, id);
        } catch (SQLException e) {
            throw error(e);
        }
    }

    public List<Application> findByCitizen(int citizenId) throws DataAccessException {
        return list(SELECT + " WHERE a.citizen_id = ? ORDER BY a.apply_date DESC, a.application_id DESC", citizenId);
    }

    // Applications for one department's schemes that are in one of the given statuses.
    public List<Application> findByDepartment(int departmentId, ApplicationStatus... statuses)
            throws DataAccessException {
        String placeholders = "";
        Object[] values = new Object[statuses.length + 1];
        values[0] = departmentId;
        for (int i = 0; i < statuses.length; i++) {
            placeholders += (i == 0) ? "?" : ", ?";
            values[i + 1] = statuses[i];
        }
        return list(SELECT + " WHERE s.department_id = ? AND a.status IN (" + placeholders + ")"
                + " ORDER BY a.apply_date DESC", values);
    }

    public List<Application> findAll() throws DataAccessException {
        return list(SELECT + " ORDER BY a.application_id DESC");
    }

    // True if the citizen already has an application for this scheme that was not rejected.
    public boolean hasActive(Connection con, int citizenId, int schemeId) throws DataAccessException {
        return count(con, "SELECT COUNT(*) FROM application WHERE citizen_id = ? AND scheme_id = ?"
                + " AND status <> 'REJECTED'", citizenId, schemeId) > 0;
    }

    public Set<Integer> activeSchemeIds(int citizenId) throws DataAccessException {
        Set<Integer> ids = new HashSet<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, "SELECT scheme_id FROM application"
                     + " WHERE citizen_id = ? AND status <> 'REJECTED'", citizenId);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                ids.add(rs.getInt(1));
            }
        } catch (SQLException e) {
            throw error(e);
        }
        return ids;
    }

    public int insert(Connection con, Application a) throws DataAccessException {
        execute(con, "INSERT INTO application (citizen_id, scheme_id, apply_date, status, priority_score, remarks)"
                        + " VALUES (?, ?, date('now','localtime'), ?, ?, ?)",
                a.getCitizenId(), a.getSchemeId(), a.getStatus(), a.getPriorityScore(), a.getRemarks());
        return lastInsertId(con);
    }

    // The WHERE clause also checks the old status, so if two officers act at the same time only one succeeds.
    public boolean updateDecision(Connection con, Application a, ApplicationStatus expectedOld)
            throws DataAccessException {
        int rows = execute(con, "UPDATE application SET status = ?, officer_id = ?, benefit_amount = ?, decision_date = ?,"
                        + " rejection_reason = ?, remarks = ? WHERE application_id = ? AND status = ?",
                a.getStatus(), a.getOfficerId(), a.getBenefitAmount(), a.getDecisionDate(),
                a.getRejectionReason(), a.getRemarks(), a.getId(), expectedOld);
        return rows == 1;
    }
}

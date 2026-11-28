package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.Application;
import com.gsms.model.ApplicationStatus;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public class ApplicationDAO extends JdbcDAO {

    private static final String SELECT =
            "SELECT a.*, c.full_name, s.scheme_name, s.department_id AS scheme_department_id, o.officer_name"
            + " FROM application a"
            + " JOIN citizen c ON c.citizen_id = a.citizen_id"
            + " JOIN scheme s ON s.scheme_id = a.scheme_id"
            + " LEFT JOIN officer o ON o.officer_id = a.officer_id";

    private static Application map(ResultSet rs) throws SQLException {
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

    public Optional<Application> findById(int id) throws DataAccessException {
        return queryOne(SELECT + " WHERE a.application_id = ?", ApplicationDAO::map, id);
    }

    public Optional<Application> findById(Connection con, int id) throws DataAccessException {
        return queryOne(con, SELECT + " WHERE a.application_id = ?", ApplicationDAO::map, id);
    }

    public List<Application> findByCitizen(int citizenId) throws DataAccessException {
        return query(SELECT + " WHERE a.citizen_id = ? ORDER BY a.apply_date DESC, a.application_id DESC",
                ApplicationDAO::map, citizenId);
    }

    /** Applications for schemes owned by a department, in the given statuses. */
    public List<Application> findByDepartment(int departmentId, ApplicationStatus... statuses)
            throws DataAccessException {
        StringBuilder in = new StringBuilder();
        Object[] params = new Object[statuses.length + 1];
        params[0] = departmentId;
        for (int i = 0; i < statuses.length; i++) {
            in.append(i == 0 ? "?" : ", ?");
            params[i + 1] = statuses[i];
        }
        return query(SELECT + " WHERE s.department_id = ? AND a.status IN (" + in + ")"
                + " ORDER BY a.apply_date DESC", ApplicationDAO::map, params);
    }

    public List<Application> findAll() throws DataAccessException {
        return query(SELECT + " ORDER BY a.application_id DESC", ApplicationDAO::map);
    }

    /** Is there an application for this citizen and scheme that is not REJECTED? */
    public boolean hasActive(Connection con, int citizenId, int schemeId) throws DataAccessException {
        return count(con, "SELECT COUNT(*) FROM application WHERE citizen_id = ? AND scheme_id = ?"
                + " AND status <> 'REJECTED'", citizenId, schemeId) > 0;
    }

    /** Scheme ids this citizen currently has live applications for (to mark them in the browse table). */
    public Set<Integer> activeSchemeIds(int citizenId) throws DataAccessException {
        return new HashSet<>(query("SELECT scheme_id FROM application WHERE citizen_id = ? AND status <> 'REJECTED'",
                rs -> rs.getInt(1), citizenId));
    }

    public int insert(Connection con, Application a) throws DataAccessException {
        return insert(con, "INSERT INTO application (citizen_id, scheme_id, apply_date, status, priority_score, remarks)"
                        + " VALUES (?, ?, date('now','localtime'), ?, ?, ?)",
                a.getCitizenId(), a.getSchemeId(), a.getStatus(), a.getPriorityScore(), a.getRemarks());
    }

    /**
     * Writes the status and decision columns. The WHERE clause re-checks the expected old
     * status so two officers acting at once cannot both succeed.
     */
    public boolean updateDecision(Connection con, Application a, ApplicationStatus expectedOld)
            throws DataAccessException {
        return update(con, "UPDATE application SET status = ?, officer_id = ?, benefit_amount = ?, decision_date = ?,"
                        + " rejection_reason = ?, remarks = ? WHERE application_id = ? AND status = ?",
                a.getStatus(), a.getOfficerId(), a.getBenefitAmount(), a.getDecisionDate(),
                a.getRejectionReason(), a.getRemarks(), a.getId(), expectedOld) == 1;
    }
}

package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.Officer;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class OfficerDAO extends JdbcDAO implements BaseDAO<Officer> {

    private static final String SELECT = "SELECT o.*, d.department_name FROM officer o"
            + " JOIN department d ON d.department_id = o.department_id";

    private static Officer map(ResultSet rs) throws SQLException {
        Officer o = new Officer();
        o.setId(rs.getInt("officer_id"));
        o.setFullName(rs.getString("officer_name"));
        o.setEmployeeCode(rs.getString("employee_code"));
        o.setDepartmentId(rs.getInt("department_id"));
        o.setDepartmentName(rs.getString("department_name"));
        o.setDesignation(rs.getString("designation"));
        o.setAssignedDistrict(rs.getString("assigned_district"));
        o.setAssignedState(rs.getString("assigned_state"));
        o.setPhone(rs.getString("phone"));
        o.setJoinDate(date(rs, "join_date"));
        o.setActive(yes(rs, "is_active"));
        return o;
    }

    @Override
    public Optional<Officer> findById(int id) throws DataAccessException {
        return queryOne(SELECT + " WHERE o.officer_id = ?", OfficerDAO::map, id);
    }

    @Override
    public List<Officer> findAll() throws DataAccessException {
        return query(SELECT + " ORDER BY o.employee_code", OfficerDAO::map);
    }

    public boolean employeeCodeExists(String code, int exceptOfficerId) throws DataAccessException {
        return count("SELECT COUNT(*) FROM officer WHERE employee_code = ? COLLATE NOCASE AND officer_id <> ?",
                code, exceptOfficerId) > 0;
    }

    @Override
    public int insert(Officer o) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            return insert(con, o);
        } catch (SQLException e) {
            throw wrap(e, "insert officer");
        }
    }

    public int insert(Connection con, Officer o) throws DataAccessException {
        return insert(con, "INSERT INTO officer (officer_name, employee_code, department_id, designation,"
                        + " assigned_district, assigned_state, phone, join_date, is_active)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                o.getFullName(), o.getEmployeeCode(), o.getDepartmentId(), o.getDesignation(),
                o.getAssignedDistrict(), o.getAssignedState(), o.getPhone(), o.getJoinDate(), o.isActive());
    }

    @Override
    public boolean update(Officer o) throws DataAccessException {
        return update("UPDATE officer SET officer_name = ?, employee_code = ?, department_id = ?, designation = ?,"
                        + " assigned_district = ?, assigned_state = ?, phone = ?, join_date = ?, is_active = ?"
                        + " WHERE officer_id = ?",
                o.getFullName(), o.getEmployeeCode(), o.getDepartmentId(), o.getDesignation(),
                o.getAssignedDistrict(), o.getAssignedState(), o.getPhone(), o.getJoinDate(), o.isActive(),
                o.getId()) == 1;
    }

    /** Fails with a foreign-key error once the officer has handled applications; deactivate instead. */
    @Override
    public boolean delete(int id) throws DataAccessException {
        return update("DELETE FROM officer WHERE officer_id = ?", id) == 1;
    }
}

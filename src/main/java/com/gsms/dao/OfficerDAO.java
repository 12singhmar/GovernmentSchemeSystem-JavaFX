package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.Officer;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class OfficerDAO extends JdbcDAO {

    private static final String SELECT = "SELECT o.*, d.department_name FROM officer o"
            + " JOIN department d ON d.department_id = o.department_id";

    private Officer map(ResultSet rs) throws SQLException {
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

    // Returns null if there is no such officer.
    public Officer findById(int id) throws DataAccessException {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, SELECT + " WHERE o.officer_id = ?", id);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw error(e);
        }
    }

    public List<Officer> findAll() throws DataAccessException {
        List<Officer> officers = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, SELECT + " ORDER BY o.employee_code");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                officers.add(map(rs));
            }
        } catch (SQLException e) {
            throw error(e);
        }
        return officers;
    }

    public boolean employeeCodeExists(String code, int exceptOfficerId) throws DataAccessException {
        return count("SELECT COUNT(*) FROM officer WHERE employee_code = ? COLLATE NOCASE AND officer_id <> ?",
                code, exceptOfficerId) > 0;
    }

    public int insert(Connection con, Officer o) throws DataAccessException {
        execute(con, "INSERT INTO officer (officer_name, employee_code, department_id, designation,"
                        + " assigned_district, assigned_state, phone, join_date, is_active)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)",
                o.getFullName(), o.getEmployeeCode(), o.getDepartmentId(), o.getDesignation(),
                o.getAssignedDistrict(), o.getAssignedState(), o.getPhone(), o.getJoinDate(), o.isActive());
        return lastInsertId(con);
    }

    public boolean update(Officer o) throws DataAccessException {
        int rows = execute("UPDATE officer SET officer_name = ?, employee_code = ?, department_id = ?, designation = ?,"
                        + " assigned_district = ?, assigned_state = ?, phone = ?, join_date = ?, is_active = ?"
                        + " WHERE officer_id = ?",
                o.getFullName(), o.getEmployeeCode(), o.getDepartmentId(), o.getDesignation(),
                o.getAssignedDistrict(), o.getAssignedState(), o.getPhone(), o.getJoinDate(), o.isActive(),
                o.getId());
        return rows == 1;
    }

    // The database refuses this once the officer has handled applications. Deactivate them instead.
    public boolean delete(int id) throws DataAccessException {
        return execute("DELETE FROM officer WHERE officer_id = ?", id) == 1;
    }
}

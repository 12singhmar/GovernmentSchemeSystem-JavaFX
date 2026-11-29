package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.Department;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class DepartmentDAO extends JdbcDAO {

    private Department map(ResultSet rs) throws SQLException {
        Department d = new Department();
        d.setId(rs.getInt("department_id"));
        d.setName(rs.getString("department_name"));
        d.setCode(rs.getString("department_code"));
        d.setMinistry(rs.getString("ministry"));
        d.setHeadName(rs.getString("head_name"));
        d.setEstablishedYear(intOrNull(rs, "established_year"));
        return d;
    }

    public List<Department> findAll() throws DataAccessException {
        List<Department> departments = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, "SELECT * FROM department ORDER BY department_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                departments.add(map(rs));
            }
        } catch (SQLException e) {
            throw error(e);
        }
        return departments;
    }

    public int insert(Department d) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            execute(con, "INSERT INTO department (department_name, department_code, ministry, head_name, established_year)"
                    + " VALUES (?, ?, ?, ?, ?)", d.getName(), d.getCode(), d.getMinistry(), d.getHeadName(),
                    d.getEstablishedYear());
            return lastInsertId(con);
        } catch (SQLException e) {
            throw error(e);
        }
    }

    public boolean update(Department d) throws DataAccessException {
        int rows = execute("UPDATE department SET department_name = ?, department_code = ?, ministry = ?, head_name = ?,"
                        + " established_year = ? WHERE department_id = ?",
                d.getName(), d.getCode(), d.getMinistry(), d.getHeadName(), d.getEstablishedYear(), d.getId());
        return rows == 1;
    }

    public boolean delete(int id) throws DataAccessException {
        return execute("DELETE FROM department WHERE department_id = ?", id) == 1;
    }
}

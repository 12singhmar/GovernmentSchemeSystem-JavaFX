package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.Department;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class DepartmentDAO extends JdbcDAO implements BaseDAO<Department> {

    private static Department map(ResultSet rs) throws SQLException {
        Department d = new Department();
        d.setId(rs.getInt("department_id"));
        d.setName(rs.getString("department_name"));
        d.setCode(rs.getString("department_code"));
        d.setMinistry(rs.getString("ministry"));
        d.setHeadName(rs.getString("head_name"));
        d.setEstablishedYear(intOrNull(rs, "established_year"));
        return d;
    }

    @Override
    public Optional<Department> findById(int id) throws DataAccessException {
        return queryOne("SELECT * FROM department WHERE department_id = ?", DepartmentDAO::map, id);
    }

    @Override
    public List<Department> findAll() throws DataAccessException {
        return query("SELECT * FROM department ORDER BY department_name", DepartmentDAO::map);
    }

    @Override
    public int insert(Department d) throws DataAccessException {
        return insert("INSERT INTO department (department_name, department_code, ministry, head_name, established_year)"
                + " VALUES (?, ?, ?, ?, ?)", d.getName(), d.getCode(), d.getMinistry(), d.getHeadName(), d.getEstablishedYear());
    }

    @Override
    public boolean update(Department d) throws DataAccessException {
        return update("UPDATE department SET department_name = ?, department_code = ?, ministry = ?, head_name = ?,"
                        + " established_year = ? WHERE department_id = ?",
                d.getName(), d.getCode(), d.getMinistry(), d.getHeadName(), d.getEstablishedYear(), d.getId()) == 1;
    }

    @Override
    public boolean delete(int id) throws DataAccessException {
        return update("DELETE FROM department WHERE department_id = ?", id) == 1;
    }
}

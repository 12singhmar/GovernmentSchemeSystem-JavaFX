package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.EligibilityRule;
import com.gsms.model.FundPool;
import com.gsms.model.Scheme;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// A scheme is always loaded together with its department, eligibility rule and fund pool.
public class SchemeDAO extends JdbcDAO {

    private static final String SELECT =
            "SELECT s.*, d.department_name, d.ministry,"
            + " r.rule_id, r.min_age, r.max_age, r.max_income, r.min_income, r.allowed_categories,"
            + " r.location_type AS rule_location, r.gender_restriction, r.min_land_acres,"
            + " p.pool_id, p.financial_year, p.total_budget, p.disbursed_amount, p.last_updated"
            + " FROM scheme s"
            + " JOIN department d ON d.department_id = s.department_id"
            + " LEFT JOIN scheme_eligibility_rules r ON r.scheme_id = s.scheme_id"
            + " LEFT JOIN scheme_fund_pool p ON p.scheme_id = s.scheme_id";

    private Scheme map(ResultSet rs) throws SQLException {
        Scheme s = new Scheme();
        s.setId(rs.getInt("scheme_id"));
        s.setName(rs.getString("scheme_name"));
        s.setCode(rs.getString("scheme_code"));
        s.setDepartmentId(rs.getInt("department_id"));
        s.setDepartmentName(rs.getString("department_name"));
        s.setCategory(rs.getString("ministry"));
        s.setSchemeType(rs.getString("scheme_type"));
        s.setDescription(rs.getString("description"));
        s.setLaunchDate(date(rs, "launch_date"));
        s.setEndDate(date(rs, "end_date"));
        s.setBaseBenefitAmount(rs.getDouble("base_benefit_amount"));
        s.setMaxBenefitAmount(rs.getDouble("max_benefit_amount"));
        s.setApplicableStates(rs.getString("applicable_states"));
        s.setActive(yes(rs, "is_active"));

        if (intOrNull(rs, "rule_id") != null) {
            EligibilityRule r = new EligibilityRule();
            r.setRuleId(rs.getInt("rule_id"));
            r.setSchemeId(s.getId());
            r.setMinAge(rs.getInt("min_age"));
            r.setMaxAge(rs.getInt("max_age"));
            r.setMaxIncome(doubleOrNull(rs, "max_income"));
            r.setMinIncome(rs.getDouble("min_income"));
            r.setAllowedCategories(rs.getString("allowed_categories"));
            r.setLocationType(rs.getString("rule_location"));
            r.setGenderRestriction(rs.getString("gender_restriction"));
            r.setMinLandAcres(rs.getDouble("min_land_acres"));
            s.setRule(r);
        }
        if (intOrNull(rs, "pool_id") != null) {
            FundPool p = new FundPool();
            p.setPoolId(rs.getInt("pool_id"));
            p.setSchemeId(s.getId());
            p.setFinancialYear(rs.getString("financial_year"));
            p.setTotalBudget(rs.getDouble("total_budget"));
            p.setDisbursedAmount(rs.getDouble("disbursed_amount"));
            p.setLastUpdated(date(rs, "last_updated"));
            s.setFundPool(p);
        }
        return s;
    }

    private List<Scheme> list(String sql, Object... values) throws DataAccessException {
        List<Scheme> schemes = new ArrayList<>();
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = prepare(con, sql, values);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                schemes.add(map(rs));
            }
        } catch (SQLException e) {
            throw error(e);
        }
        return schemes;
    }

    // Returns null if there is no such scheme.
    public Scheme findById(Connection con, int id) throws DataAccessException {
        try (PreparedStatement ps = prepare(con, SELECT + " WHERE s.scheme_id = ?", id);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return map(rs);
            }
            return null;
        } catch (SQLException e) {
            throw error(e);
        }
    }

    public Scheme findById(int id) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            return findById(con, id);
        } catch (SQLException e) {
            throw error(e);
        }
    }

    public List<Scheme> findAll() throws DataAccessException {
        return list(SELECT + " ORDER BY s.scheme_name");
    }

    public List<Scheme> findByDepartment(int departmentId) throws DataAccessException {
        return list(SELECT + " WHERE s.department_id = ? ORDER BY s.scheme_name", departmentId);
    }

    public int insert(Connection con, Scheme s) throws DataAccessException {
        execute(con, "INSERT INTO scheme (scheme_name, scheme_code, department_id, scheme_type, description,"
                        + " launch_date, end_date, base_benefit_amount, max_benefit_amount, applicable_states, is_active)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                s.getName(), s.getCode(), s.getDepartmentId(), s.getSchemeType(), s.getDescription(),
                s.getLaunchDate(), s.getEndDate(), s.getBaseBenefitAmount(), s.getMaxBenefitAmount(),
                s.getApplicableStates(), s.isActive());
        return lastInsertId(con);
    }

    public boolean update(Connection con, Scheme s) throws DataAccessException {
        int rows = execute(con, "UPDATE scheme SET scheme_name = ?, scheme_code = ?, department_id = ?, scheme_type = ?,"
                        + " description = ?, launch_date = ?, end_date = ?, base_benefit_amount = ?,"
                        + " max_benefit_amount = ?, applicable_states = ?, is_active = ? WHERE scheme_id = ?",
                s.getName(), s.getCode(), s.getDepartmentId(), s.getSchemeType(), s.getDescription(),
                s.getLaunchDate(), s.getEndDate(), s.getBaseBenefitAmount(), s.getMaxBenefitAmount(),
                s.getApplicableStates(), s.isActive(), s.getId());
        return rows == 1;
    }

    public boolean setActive(int schemeId, boolean active) throws DataAccessException {
        return execute("UPDATE scheme SET is_active = ? WHERE scheme_id = ?", active, schemeId) == 1;
    }

    // The database refuses this if the scheme has applications. Its rule and fund pool are deleted with it.
    public boolean delete(int id) throws DataAccessException {
        return execute("DELETE FROM scheme WHERE scheme_id = ?", id) == 1;
    }
}

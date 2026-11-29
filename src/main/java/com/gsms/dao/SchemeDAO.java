package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.EligibilityRule;
import com.gsms.model.FundPool;
import com.gsms.model.Scheme;
import com.gsms.util.DBConnection;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Schemes are always loaded together with their department name, eligibility rule and fund pool. */
public class SchemeDAO extends JdbcDAO implements BaseDAO<Scheme> {

    private static final String SELECT =
            "SELECT s.*, d.department_name, d.ministry,"
            + " r.rule_id, r.min_age, r.max_age, r.max_income, r.min_income, r.allowed_categories,"
            + " r.location_type AS rule_location, r.gender_restriction, r.min_land_acres,"
            + " p.pool_id, p.financial_year, p.total_budget, p.disbursed_amount, p.last_updated"
            + " FROM scheme s"
            + " JOIN department d ON d.department_id = s.department_id"
            + " LEFT JOIN scheme_eligibility_rules r ON r.scheme_id = s.scheme_id"
            + " LEFT JOIN scheme_fund_pool p ON p.scheme_id = s.scheme_id";

    static Scheme map(ResultSet rs) throws SQLException {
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

    @Override
    public Optional<Scheme> findById(int id) throws DataAccessException {
        return queryOne(SELECT + " WHERE s.scheme_id = ?", SchemeDAO::map, id);
    }

    public Optional<Scheme> findById(Connection con, int id) throws DataAccessException {
        return queryOne(con, SELECT + " WHERE s.scheme_id = ?", SchemeDAO::map, id);
    }

    @Override
    public List<Scheme> findAll() throws DataAccessException {
        return query(SELECT + " ORDER BY s.scheme_name", SchemeDAO::map);
    }

    public List<Scheme> findByDepartment(int departmentId) throws DataAccessException {
        return query(SELECT + " WHERE s.department_id = ? ORDER BY s.scheme_name", SchemeDAO::map, departmentId);
    }

    @Override
    public int insert(Scheme s) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            return insert(con, s);
        } catch (SQLException e) {
            throw wrap(e, "insert scheme");
        }
    }

    public int insert(Connection con, Scheme s) throws DataAccessException {
        return insert(con, "INSERT INTO scheme (scheme_name, scheme_code, department_id, scheme_type, description,"
                        + " launch_date, end_date, base_benefit_amount, max_benefit_amount, applicable_states, is_active)"
                        + " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                s.getName(), s.getCode(), s.getDepartmentId(), s.getSchemeType(), s.getDescription(),
                s.getLaunchDate(), s.getEndDate(), s.getBaseBenefitAmount(), s.getMaxBenefitAmount(),
                s.getApplicableStates(), s.isActive());
    }

    @Override
    public boolean update(Scheme s) throws DataAccessException {
        try (Connection con = DBConnection.getConnection()) {
            return update(con, s);
        } catch (SQLException e) {
            throw wrap(e, "update scheme");
        }
    }

    public boolean update(Connection con, Scheme s) throws DataAccessException {
        return update(con, "UPDATE scheme SET scheme_name = ?, scheme_code = ?, department_id = ?, scheme_type = ?,"
                        + " description = ?, launch_date = ?, end_date = ?, base_benefit_amount = ?,"
                        + " max_benefit_amount = ?, applicable_states = ?, is_active = ? WHERE scheme_id = ?",
                s.getName(), s.getCode(), s.getDepartmentId(), s.getSchemeType(), s.getDescription(),
                s.getLaunchDate(), s.getEndDate(), s.getBaseBenefitAmount(), s.getMaxBenefitAmount(),
                s.getApplicableStates(), s.isActive(), s.getId()) == 1;
    }

    public boolean setActive(int schemeId, boolean active) throws DataAccessException {
        return update("UPDATE scheme SET is_active = ? WHERE scheme_id = ?", active, schemeId) == 1;
    }

    /** Fails with a foreign-key error if applications exist; rule and pool rows cascade. */
    @Override
    public boolean delete(int id) throws DataAccessException {
        return update("DELETE FROM scheme WHERE scheme_id = ?", id) == 1;
    }
}

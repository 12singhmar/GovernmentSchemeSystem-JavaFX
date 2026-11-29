package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.FundPool;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class FundDAO extends JdbcDAO {

    // Returns null if the scheme has no fund pool.
    public FundPool findByScheme(Connection con, int schemeId) throws DataAccessException {
        try (PreparedStatement ps = prepare(con, "SELECT * FROM scheme_fund_pool WHERE scheme_id = ?", schemeId);
             ResultSet rs = ps.executeQuery()) {
            if (!rs.next()) {
                return null;
            }
            FundPool p = new FundPool();
            p.setPoolId(rs.getInt("pool_id"));
            p.setSchemeId(rs.getInt("scheme_id"));
            p.setFinancialYear(rs.getString("financial_year"));
            p.setTotalBudget(rs.getDouble("total_budget"));
            p.setDisbursedAmount(rs.getDouble("disbursed_amount"));
            p.setLastUpdated(date(rs, "last_updated"));
            return p;
        } catch (SQLException e) {
            throw error(e);
        }
    }

    // Creates the pool, or changes its year and budget. The amount already paid is not touched.
    public void saveBudget(Connection con, FundPool p) throws DataAccessException {
        execute(con, "INSERT INTO scheme_fund_pool (scheme_id, financial_year, total_budget) VALUES (?, ?, ?)"
                        + " ON CONFLICT(scheme_id) DO UPDATE SET financial_year = excluded.financial_year,"
                        + " total_budget = excluded.total_budget, last_updated = date('now','localtime')",
                p.getSchemeId(), p.getFinancialYear(), p.getTotalBudget());
    }

    // Adds a payment to the amount paid. The table's CHECK constraint stops it going over the budget.
    public void addDisbursed(Connection con, int schemeId, double amount) throws DataAccessException {
        int rows = execute(con, "UPDATE scheme_fund_pool SET disbursed_amount = ROUND(disbursed_amount + ?, 2),"
                + " last_updated = date('now','localtime') WHERE scheme_id = ?", amount, schemeId);
        if (rows != 1) {
            throw new DataAccessException("No fund pool exists for scheme " + schemeId);
        }
    }
}

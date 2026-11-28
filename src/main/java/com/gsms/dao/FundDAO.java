package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.FundPool;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class FundDAO extends JdbcDAO {

    private static FundPool map(ResultSet rs) throws SQLException {
        FundPool p = new FundPool();
        p.setPoolId(rs.getInt("pool_id"));
        p.setSchemeId(rs.getInt("scheme_id"));
        p.setFinancialYear(rs.getString("financial_year"));
        p.setTotalBudget(rs.getDouble("total_budget"));
        p.setDisbursedAmount(rs.getDouble("disbursed_amount"));
        p.setLastUpdated(date(rs, "last_updated"));
        return p;
    }

    public Optional<FundPool> findByScheme(Connection con, int schemeId) throws DataAccessException {
        return queryOne(con, "SELECT * FROM scheme_fund_pool WHERE scheme_id = ?", FundDAO::map, schemeId);
    }

    /** Create the pool or change its year/budget. disbursed_amount is never touched here. */
    public void saveBudget(Connection con, FundPool p) throws DataAccessException {
        update(con, "INSERT INTO scheme_fund_pool (scheme_id, financial_year, total_budget) VALUES (?, ?, ?)"
                        + " ON CONFLICT(scheme_id) DO UPDATE SET financial_year = excluded.financial_year,"
                        + " total_budget = excluded.total_budget, last_updated = date('now','localtime')",
                p.getSchemeId(), p.getFinancialYear(), p.getTotalBudget());
    }

    /** Deduct a payment from the pool. The table's CHECK (disbursed <= budget) is the last line of defence. */
    public void addDisbursed(Connection con, int schemeId, double amount) throws DataAccessException {
        int rows = update(con, "UPDATE scheme_fund_pool SET disbursed_amount = ROUND(disbursed_amount + ?, 2),"
                + " last_updated = date('now','localtime') WHERE scheme_id = ?", amount, schemeId);
        if (rows != 1) {
            throw new DataAccessException("No fund pool exists for scheme " + schemeId);
        }
    }
}

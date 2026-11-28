package com.gsms.dao;

import com.gsms.exception.DataAccessException;
import com.gsms.model.Disbursement;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

public class DisbursementDAO extends JdbcDAO {

    private static final String SELECT =
            "SELECT f.*, s.scheme_name, c.full_name FROM fund_disbursement f"
            + " JOIN application a ON a.application_id = f.application_id"
            + " JOIN scheme s ON s.scheme_id = a.scheme_id"
            + " JOIN citizen c ON c.citizen_id = a.citizen_id";

    private static Disbursement map(ResultSet rs) throws SQLException {
        Disbursement d = new Disbursement();
        d.setId(rs.getInt("disbursement_id"));
        d.setApplicationId(rs.getInt("application_id"));
        d.setSchemeName(rs.getString("scheme_name"));
        d.setCitizenName(rs.getString("full_name"));
        d.setAmount(rs.getDouble("amount"));
        d.setDisbursementDate(date(rs, "disbursement_date"));
        d.setPaymentMode(rs.getString("payment_mode"));
        d.setTransactionRef(rs.getString("transaction_ref"));
        d.setBankAccount(rs.getString("bank_account"));
        d.setStatus(rs.getString("status"));
        d.setDisbursedBy(intOrNull(rs, "disbursed_by"));
        return d;
    }

    public int insert(Connection con, Disbursement d) throws DataAccessException {
        return insert(con, "INSERT INTO fund_disbursement (application_id, amount, disbursement_date, payment_mode,"
                        + " transaction_ref, bank_account, status, disbursed_by)"
                        + " VALUES (?, ?, date('now','localtime'), ?, ?, ?, ?, ?)",
                d.getApplicationId(), d.getAmount(), d.getPaymentMode(), d.getTransactionRef(),
                d.getBankAccount(), d.getStatus(), d.getDisbursedBy());
    }

    public List<Disbursement> findByCitizen(int citizenId) throws DataAccessException {
        return query(SELECT + " WHERE a.citizen_id = ? ORDER BY f.disbursement_date DESC", DisbursementDAO::map, citizenId);
    }

    public List<Disbursement> findByDepartment(int departmentId) throws DataAccessException {
        return query(SELECT + " WHERE s.department_id = ? ORDER BY f.disbursement_date DESC, f.disbursement_id DESC",
                DisbursementDAO::map, departmentId);
    }

    public int countForApplication(int applicationId) throws DataAccessException {
        return count("SELECT COUNT(*) FROM fund_disbursement WHERE application_id = ?", applicationId);
    }
}

package com.gsms.service;

import com.gsms.exception.DataAccessException;
import com.gsms.exception.GsmsException;
import com.gsms.util.DBConnection;
import com.gsms.util.LoggerUtil;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.logging.Logger;

/**
 * Runs several DAO calls as one JDBC transaction: commit if every step succeeds,
 * roll back everything if any step throws. Replaces the COMMIT / ROLLBACK blocks
 * of the Oracle procedures.
 */
public final class Transaction {

    private static final Logger LOG = LoggerUtil.getLogger(Transaction.class);

    @FunctionalInterface
    public interface Work<T> {
        T run(Connection con) throws GsmsException;
    }

    private Transaction() {
    }

    public static <T> T run(String name, Work<T> work) throws GsmsException {
        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                T result = work.run(con);
                con.commit();
                LOG.fine("Committed: " + name);
                return result;
            } catch (GsmsException | RuntimeException e) {
                con.rollback();
                LOG.warning("Rolled back '" + name + "': " + e.getMessage());
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Transaction '" + name + "' failed: " + e.getMessage(), e);
        }
    }
}

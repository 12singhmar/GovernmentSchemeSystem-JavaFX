package com.gsms.service;

import com.gsms.util.DBConnection;
import com.gsms.util.DatabaseInitializer;
import com.gsms.util.Session;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/** Every test starts from a freshly seeded database and a logged-out session. */
abstract class TestDb {

    protected final AuthService auth = new AuthService();

    static {
        System.setProperty("db.path", "target/test-db/service-test.db");
        System.setProperty("log.file", "target/test.log");
    }

    @BeforeEach
    void freshDatabase() throws Exception {
        new java.io.File("target/test-db").mkdirs();
        DatabaseInitializer.rebuild();
        Session.end();
    }

    @AfterEach
    void logout() {
        Session.end();
        System.clearProperty("debug.simulate.disbursement.failure");
    }

    protected void loginAs(String username) throws Exception {
        String password = username.equals("admin") ? "admin123"
                : username.startsWith("emp") || username.startsWith("sup") ? "officer123" : "citizen123";
        auth.login(username, password);
    }

    /** Id of the given citizen's application to a scheme (newest if several). */
    protected static int appId(String citizenUsername, int schemeId) throws Exception {
        return number("SELECT a.application_id FROM application a JOIN user_account u ON u.citizen_id = a.citizen_id"
                + " WHERE u.username = ? AND a.scheme_id = ? ORDER BY a.application_id DESC LIMIT 1",
                citizenUsername, schemeId).intValue();
    }

    protected static Number number(String sql, Object... params) throws Exception {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? (Number) rs.getObject(1) : 0;
            }
        }
    }

    protected static String text(String sql, Object... params) throws Exception {
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setObject(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }

    protected static double poolDisbursed(int schemeId) throws Exception {
        return number("SELECT disbursed_amount FROM scheme_fund_pool WHERE scheme_id = ?", schemeId).doubleValue();
    }
}

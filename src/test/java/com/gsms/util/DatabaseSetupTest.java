package com.gsms.util;

import com.gsms.exception.DataAccessException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Phase 1 check: builds a fresh database in a temp folder from the SQL scripts and probes it. */
class DatabaseSetupTest {

    @TempDir
    static Path tempDir;

    @BeforeAll
    static void buildDatabase() throws DataAccessException {
        System.setProperty("db.path", tempDir.resolve("test.db").toString());
        // log stays open until the JVM exits, so keep it out of the temp dir (Windows can't delete it)
        System.setProperty("log.file", "target/test.log");
        DatabaseInitializer.ensureDatabase();
    }

    private static int count(String sql) throws Exception {
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getInt(1);
        }
    }

    @Test
    void seedDataIsLoaded() throws Exception {
        assertEquals(7, count("SELECT COUNT(*) FROM department"));
        assertEquals(10, count("SELECT COUNT(*) FROM scheme"));
        assertEquals(31, count("SELECT COUNT(*) FROM officer"));
        assertEquals(156, count("SELECT COUNT(*) FROM citizen"));
        assertEquals(1, count("SELECT COUNT(*) FROM user_account WHERE role = 'ADMIN'"));
        assertTrue(count("SELECT COUNT(*) FROM application") > 100);
    }

    @Test
    void foreignKeysAreOnForEveryConnection() throws Exception {
        assertEquals(1, count("PRAGMA foreign_keys"));
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(
                     "INSERT INTO application (citizen_id, scheme_id) VALUES (?, ?)")) {
            ps.setInt(1, 1);
            ps.setInt(2, 999); // no such scheme
            assertThrows(SQLException.class, ps::executeUpdate);
        }
    }

    @Test
    void viewsWork() throws Exception {
        assertEquals(10, count("SELECT COUNT(*) FROM v_scheme_fund_status"));
        assertEquals(count("SELECT COUNT(*) FROM application"),
                count("SELECT COUNT(*) FROM v_application_pipeline"));
    }

    @Test
    void splitterIgnoresSemicolonsInStringsAndComments() {
        List<String> parts = DatabaseInitializer.splitStatements(
                "-- a comment; with a semicolon\nSELECT 'a;b';\nSELECT 'it''s';  SELECT 3");
        assertEquals(List.of("SELECT 'a;b'", "SELECT 'it''s'", "SELECT 3"), parts);
    }
}

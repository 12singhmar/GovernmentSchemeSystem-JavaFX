package com.gsms.util;

import com.gsms.exception.DataAccessException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * Creates the database on first run by executing db/schema.sql and db/seed.sql
 * from the classpath inside one transaction. If anything fails, nothing is kept.
 */
public final class DatabaseInitializer {

    private static final Logger LOG = LoggerUtil.getLogger(DatabaseInitializer.class);
    private static final String SCHEMA = "/db/schema.sql";
    private static final String SEED = "/db/seed.sql";

    private DatabaseInitializer() {
    }

    /** Builds the database if the file is missing (or if db.reset.on.start=true). */
    public static void ensureDatabase() throws DataAccessException {
        Path db = DBConnection.getDatabasePath();
        boolean reset = ConfigLoader.getBoolean("db.reset.on.start", false);
        try {
            if (reset) {
                Files.deleteIfExists(db);
            }
            if (Files.exists(db) && Files.size(db) > 0) {
                LOG.info("Using existing database " + db);
                return;
            }
            if (db.getParent() != null) {
                Files.createDirectories(db.getParent());
            }
        } catch (IOException e) {
            throw new DataAccessException("Cannot prepare database folder for " + db, e);
        }
        LOG.info("Creating database " + db);
        rebuild();
    }

    /** Drops and recreates every table, then loads the seed data. */
    public static void rebuild() throws DataAccessException {
        List<String> statements = new ArrayList<>();
        statements.addAll(splitStatements(readResource(SCHEMA)));
        statements.addAll(splitStatements(readResource(SEED)));

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (Statement st = con.createStatement()) {
                for (String sql : statements) {
                    String upper = sql.toUpperCase();
                    // transaction control and PRAGMAs are handled by JDBC / DBConnection instead
                    if (upper.startsWith("BEGIN") || upper.startsWith("COMMIT") || upper.startsWith("PRAGMA")) {
                        continue;
                    }
                    st.executeUpdate(sql);
                }
                con.commit();
                LOG.info("Database created: " + statements.size() + " statements executed");
            } catch (SQLException e) {
                con.rollback();
                throw new DataAccessException("Database setup failed and was rolled back: " + e.getMessage(), e);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Database setup failed: " + e.getMessage(), e);
        }
    }

    private static String readResource(String name) throws DataAccessException {
        InputStream in = DatabaseInitializer.class.getResourceAsStream(name);
        if (in == null) {
            throw new DataAccessException("Missing resource " + name);
        }
        StringBuilder sb = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append('\n');
            }
        } catch (IOException e) {
            throw new DataAccessException("Cannot read " + name, e);
        }
        return sb.toString();
    }

    /**
     * Splits an SQL script on ';' while ignoring semicolons inside '...' strings
     * and in -- line comments. Comments are dropped from the output.
     */
    static List<String> splitStatements(String script) {
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inString = false;
        int i = 0;
        while (i < script.length()) {
            char c = script.charAt(i);
            if (!inString && c == '-' && i + 1 < script.length() && script.charAt(i + 1) == '-') {
                while (i < script.length() && script.charAt(i) != '\n') {
                    i++;
                }
                continue;
            }
            if (c == '\'') {
                inString = !inString; // '' inside a string toggles twice, so it stays correct
            }
            if (c == ';' && !inString) {
                String sql = current.toString().trim();
                if (!sql.isEmpty()) {
                    result.add(sql);
                }
                current.setLength(0);
            } else {
                current.append(c);
            }
            i++;
        }
        String tail = current.toString().trim();
        if (!tail.isEmpty()) {
            result.add(tail);
        }
        return result;
    }
}

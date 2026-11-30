package com.studybuddy.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Central place for database connectivity (JDBC + SQLite).
 *
 * <p>The JDBC URL is read from the system property {@code studybuddy.db.url},
 * then the env var {@code STUDYBUDDY_DB_URL}, and defaults to a local file.
 */
public final class DBConnection {

    private static final String DEFAULT_URL = "jdbc:sqlite:studybuddy.db";

    static {
        try {
            Class.forName("org.sqlite.JDBC"); // make sure the driver is registered inside the web container
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private DBConnection() { }

    /** @return the JDBC URL currently in use */
    public static String url() {
        String fromProp = System.getProperty("studybuddy.db.url");
        if (fromProp != null && !fromProp.isBlank()) return fromProp;
        String fromEnv = System.getenv("STUDYBUDDY_DB_URL");
        return (fromEnv != null && !fromEnv.isBlank()) ? fromEnv : DEFAULT_URL;
    }

    /** Opens a new connection with foreign keys enabled. Callers must close it. */
    public static Connection get() throws SQLException {
        Connection c = DriverManager.getConnection(url());
        try (Statement s = c.createStatement()) {
            s.execute("PRAGMA foreign_keys = ON");
        }
        return c;
    }

    /** Creates the tables from {@code schema.sql} if they do not exist yet. */
    public static void initSchema() {
        try (InputStream in = DBConnection.class.getResourceAsStream("/schema.sql")) {
            if (in == null) throw new IllegalStateException("schema.sql not found on classpath");
            String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            try (Connection c = get(); Statement st = c.createStatement()) {
                for (String stmt : sql.split(";")) {
                    // drop "--" comment lines, then run the statement if anything is left
                    String cleaned = stmt.lines()
                            .filter(l -> !l.strip().startsWith("--"))
                            .reduce("", (a, b) -> a + b + "\n").strip();
                    if (!cleaned.isEmpty()) st.execute(cleaned);
                }
            }
        } catch (IOException | SQLException e) {
            throw new DataAccessException("Could not initialise database schema", e);
        }
    }
}

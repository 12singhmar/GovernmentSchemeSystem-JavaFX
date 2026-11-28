package com.gsms.util;

import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Reads config.properties once and serves values to the rest of the app.
 * Lookup order: JVM system property (-Ddb.path=...) -> ./config.properties -> built-in default.
 */
public final class ConfigLoader {

    private static final String FILE_NAME = "config.properties";
    private static final Properties PROPS = new Properties();

    static {
        Path external = Path.of(FILE_NAME);
        try {
            if (Files.exists(external)) {
                try (Reader in = new FileReader(external.toFile(), StandardCharsets.UTF_8)) {
                    PROPS.load(in);
                }
            } else {
                InputStream res = ConfigLoader.class.getResourceAsStream("/" + FILE_NAME);
                if (res != null) {
                    try (Reader in = new InputStreamReader(res, StandardCharsets.UTF_8)) {
                        PROPS.load(in);
                    }
                }
            }
        } catch (IOException e) {
            // Logging is not set up yet (it reads its settings from here), so print and use defaults.
            System.err.println("Could not read " + FILE_NAME + ", using defaults: " + e.getMessage());
        }
    }

    private ConfigLoader() {
    }

    public static String get(String key, String defaultValue) {
        String sys = System.getProperty(key);
        if (sys != null) {
            return sys;
        }
        return PROPS.getProperty(key, defaultValue);
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(get(key, String.valueOf(defaultValue)));
    }
}

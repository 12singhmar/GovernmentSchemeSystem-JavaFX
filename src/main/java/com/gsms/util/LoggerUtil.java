package com.gsms.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

/**
 * Sets up java.util.logging once: everything under the "com.gsms" logger goes to
 * logs/app.log (appending) and to the console.
 * Usage in any class:  private static final Logger LOG = LoggerUtil.getLogger(MyClass.class);
 */
public final class LoggerUtil {

    private static final Logger ROOT = Logger.getLogger("com.gsms");
    private static boolean initialised = false;

    private LoggerUtil() {
    }

    public static synchronized void init() {
        if (initialised) {
            return;
        }
        initialised = true;
        System.setProperty("java.util.logging.SimpleFormatter.format",
                "%1$tF %1$tT %4$-7s %3$s - %5$s%6$s%n");

        Level level = Level.parse(ConfigLoader.get("log.level", "INFO"));
        ROOT.setLevel(level);
        ROOT.setUseParentHandlers(false);

        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(level);
        console.setFormatter(new SimpleFormatter());
        ROOT.addHandler(console);

        Path logFile = Path.of(ConfigLoader.get("log.file", "logs/app.log"));
        try {
            if (logFile.getParent() != null) {
                Files.createDirectories(logFile.getParent());
            }
            FileHandler file = new FileHandler(logFile.toString(), true);
            file.setEncoding("UTF-8");
            file.setLevel(level);
            file.setFormatter(new SimpleFormatter());
            ROOT.addHandler(file);
        } catch (IOException e) {
            ROOT.log(Level.WARNING, "Could not open log file " + logFile + "; console only", e);
        }
    }

    public static Logger getLogger(Class<?> type) {
        init();
        return Logger.getLogger(type.getName());
    }
}

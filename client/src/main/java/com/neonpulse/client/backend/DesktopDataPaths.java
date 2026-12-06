package com.neonpulse.client.backend;

import net.harawata.appdirs.AppDirs;
import net.harawata.appdirs.AppDirsFactory;
import net.harawata.appdirs.impl.UnixAppDirs;

import java.io.File;
import java.nio.file.Path;
import java.util.Map;

public final class DesktopDataPaths {
    private static final String DATA_DIR_ENV = "NEONPULSE_DATA_DIR";
    private static final String APP_DIRECTORY = "neonpulse";

    private DesktopDataPaths() {
    }

    public static Path scoreDatabase() {
        return dataDirectory().resolve("scores.sqlite3");
    }

    public static Path settingsFile() {
        return dataDirectory().resolve("settings.properties");
    }

    private static Path dataDirectory() {
        String override = System.getenv(DATA_DIR_ENV);
        if (override != null) {
            Path path = localPath(override);
            if (!path.isAbsolute()) {
                throw new IllegalArgumentException(DATA_DIR_ENV + " must be an absolute local directory");
            }
            return path.normalize();
        }

        AppDirs appDirs = AppDirsFactory.getInstance();
        Path base = localPath(appDirs.getUserDataDir(null, null, null, false));
        if (!base.isAbsolute() && appDirs instanceof UnixAppDirs) {
            base = localPath(new UnixAppDirs(Map.of()).getUserDataDir(null, null, null, false));
        }
        if (!base.isAbsolute()) {
            throw new IllegalStateException("Cannot resolve an absolute desktop data directory");
        }
        return base.resolve(APP_DIRECTORY).normalize();
    }

    private static Path localPath(String directory) {
        if (File.separatorChar == '\\' && directory.replace('\\', '/').startsWith("//")) {
            throw new IllegalArgumentException(
                    "Network-share paths are not supported. Set " + DATA_DIR_ENV + " to an absolute local directory.");
        }
        return Path.of(directory);
    }
}

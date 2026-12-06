package com.neonpulse.client.backend;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Persists the backend base URL edited in the settings screen.
 *
 * <p>Precedence when loading: saved value, then the
 * {@code NEONPULSE_BACKEND_URL} environment variable, then the default.
 */
public final class BackendUrlSettings {

    public static final String DEFAULT_URL = "http://localhost:8080";
    public static final String ENV_VAR = "NEONPULSE_BACKEND_URL";
    static final String KEY = "backendUrl";

    private final Path file;

    public BackendUrlSettings(Path file) {
        this.file = file;
    }

    public Path file() {
        return file;
    }

    public String load() {
        return resolve(readSaved(), System.getenv(ENV_VAR));
    }

    static String resolve(String saved, String environment) {
        String value = firstValid(saved, environment);
        return value != null ? value : DEFAULT_URL;
    }

    private static String firstValid(String... candidates) {
        for (String candidate : candidates) {
            if (candidate == null || candidate.isBlank()) {
                continue;
            }
            try {
                return normalize(candidate);
            } catch (IllegalArgumentException ignored) {
                // Try the next source.
            }
        }
        return null;
    }

    private String readSaved() {
        if (!Files.isRegularFile(file)) {
            return null;
        }
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            properties.load(reader);
        } catch (IOException e) {
            return null;
        }
        return properties.getProperty(KEY);
    }

    public void save(String url) throws IOException {
        Properties properties = new Properties();
        if (Files.isRegularFile(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                properties.load(reader);
            }
        }
        properties.setProperty(KEY, normalize(url));
        Path parent = file.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            properties.store(writer, "NEON PULSE desktop settings");
        }
    }

    /**
     * Removes control, zero-width and non-ASCII space characters and trims.
     *
     * <p>Pasted URLs often carry invisible characters such as a
     * non-breaking space, which would otherwise make an apparently
     * correct URL fail validation.
     */
    public static String sanitize(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder cleaned = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            if (Character.isISOControl(c)
                    || c == '\u200B' || c == '\u200C' || c == '\u200D' || c == '\uFEFF'
                    || (Character.isSpaceChar(c) && c != ' ')) {
                continue;
            }
            cleaned.append(c);
        }
        return cleaned.toString().strip();
    }

    private static boolean hasHttpScheme(String value) {
        return value.regionMatches(true, 0, "http://", 0, 7)
                || value.regionMatches(true, 0, "https://", 0, 8);
    }

    private static boolean hasExplicitScheme(String value) {
        return value.matches("^[A-Za-z][A-Za-z0-9+.\\-]*://.*");
    }

    private static String defaultScheme(String value) {
        String authority = value;
        int slash = authority.indexOf('/');
        if (slash >= 0) {
            authority = authority.substring(0, slash);
        }
        String host;
        if (authority.startsWith("[")) {
            int close = authority.indexOf(']');
            host = close > 0 ? authority.substring(0, close + 1) : authority;
        } else {
            int colon = authority.indexOf(':');
            host = colon >= 0 ? authority.substring(0, colon) : authority;
        }
        host = host.toLowerCase();
        boolean loopback = host.equals("localhost")
                || host.startsWith("127.")
                || host.equals("0.0.0.0")
                || host.equals("[::1]")
                || host.equals("::1");
        return loopback ? "http://" : "https://";
    }

    /**
     * Returns an http(s) base URL without a trailing slash.
     *
     * <p>A missing scheme is added before validation: {@code https://},
     * or {@code http://} for loopback hosts.
     *
     * @throws IllegalArgumentException when the value is not a usable base URL
     */
    public static String normalize(String raw) {
        String value = sanitize(raw);
        if (value.isEmpty()) {
            throw new IllegalArgumentException("Backend URL is required");
        }
        if (!hasHttpScheme(value)) {
            if (hasExplicitScheme(value)) {
                throw new IllegalArgumentException("Backend URL must start with http:// or https://");
            }
            value = defaultScheme(value) + value;
        }
        URI uri;
        try {
            uri = new URI(value);
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Backend URL is not valid", e);
        }
        String scheme = uri.getScheme();
        if (scheme == null
                || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
            throw new IllegalArgumentException("Backend URL must start with http:// or https://");
        }
        if (uri.getHost() == null || uri.getHost().isBlank()) {
            throw new IllegalArgumentException("Backend URL needs a host");
        }
        if (uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null) {
            throw new IllegalArgumentException("Backend URL cannot have credentials, a query or a fragment");
        }
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }
}

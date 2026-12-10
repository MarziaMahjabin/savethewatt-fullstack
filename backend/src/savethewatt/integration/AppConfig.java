package savethewatt.integration;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Reads the evaluator's local config.txt using String operations and no Collections. */
public final class AppConfig {
    private String aiKey = "";
    private String aiModel = AIHelper.DEFAULT_MODEL;
    private String weatherKey = "";

    /** Loads KEY=value lines; a missing file is valid and leaves AI in fallback mode. */
    public static AppConfig load(Path path) throws IOException {
        AppConfig config = new AppConfig();
        if (!Files.exists(path)) return config;
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (lineNumber == 1 && line.startsWith("\uFEFF")) line = line.substring(1);
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int separator = line.indexOf('=');
                if (separator <= 0) throw new IOException("Invalid config.txt syntax on line " + lineNumber + ".");
                String key = line.substring(0, separator).trim();
                String value = line.substring(separator + 1).trim();
                switch (key) {
                    case "OPENAI_API_KEY" -> config.aiKey = value;
                    case "OPENAI_MODEL" -> config.aiModel = value;
                    case "GOOGLE_WEATHER_API_KEY" -> config.weatherKey = value;
                    default -> throw new IOException("Unknown config.txt setting on line " + lineNumber + ".");
                }
            }
        }
        return config;
    }

    /** Returns the server-only AI key; never include it in a report, response or log. */
    String getAiKey() { return aiKey; }

    /** Returns the configured model name. */
    String getAiModel() { return aiModel; }

    /** Returns the optional weather key for the separate weather integration. */
    public String getWeatherKey() { return weatherKey; }

    /** Finds config.txt consistently in IDE, repository-root and backend working directories. */
    public static Path defaultPath() {
        String explicit = System.getenv("CONFIG_FILE");
        if (explicit != null && !explicit.isBlank()) return Path.of(explicit);
        if (Files.exists(Path.of("config.txt"))) return Path.of("config.txt");
        return Files.isDirectory(Path.of("backend")) ? Path.of("backend", "config.txt") : Path.of("config.txt");
    }
}

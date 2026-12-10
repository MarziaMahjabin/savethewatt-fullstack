package savethewatt;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Scanner;
import savethewatt.console.ConsoleMenu;
import savethewatt.integration.AIHelper;
import savethewatt.integration.AppConfig;
import savethewatt.integration.EnergyAdvisor;
import savethewatt.integration.WeatherService;
import savethewatt.server.WebServer;
import savethewatt.service.EnergyManager;
import savethewatt.service.FrontendService;
import savethewatt.service.ReportGenerator;
import savethewatt.storage.FileManager;

/** Starts the Scanner console or the React-connected server with the same Java services and TXT data. */
public class Main {
    /** Accepts --console, --web, --config PATH and --data PATH; the web server is the default. */
    public static void main(String[] args) {
        try {
            boolean console = false;
            Path config = AppConfig.defaultPath();
            String defaultData = java.nio.file.Files.isDirectory(Path.of("backend")) ? "backend/data" : "data";
            Path data = Path.of(System.getenv().getOrDefault("DATA_DIR", defaultData));
            for (int i = 0; i < args.length; i++) {
                switch (args[i]) {
                    case "--console" -> console = true;
                    case "--web" -> console = false;
                    case "--config" -> {
                        if (++i == args.length) throw new IllegalArgumentException("Provide the config.txt path.");
                        config = Path.of(args[i]);
                    }
                    case "--data" -> {
                        if (++i == args.length) throw new IllegalArgumentException("Provide the data directory.");
                        data = Path.of(args[i]);
                    }
                    case "--help" -> {
                        System.out.println("SaveTheWatt: --console or --web [--config PATH] [--data PATH]");
                        return;
                    }
                    default -> throw new IllegalArgumentException("Unknown startup option: " + args[i]);
                }
            }
            EnergyManager manager = new EnergyManager(new FileManager(data));
            String weatherKey = "";
            try { weatherKey = AppConfig.load(config).getWeatherKey(); }
            catch (IOException error) { System.err.println("config.txt could not be read; external services will use their fallback states."); }
            WeatherService weather = new WeatherService(weatherKey);
            AIHelper ai = new AIHelper(config);
            if (console) {
                EnergyAdvisor advisor = new EnergyAdvisor(ai, weather, new ReportGenerator());
                FrontendService ui = new FrontendService(manager, advisor, weather);
                try (Scanner scanner = new Scanner(System.in, java.nio.charset.StandardCharsets.UTF_8)) {
                    new ConsoleMenu(scanner, System.out, manager, ui).run();
                }
            } else {
                int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));
                WebServer server = new WebServer(port, manager, weather, ai,
                    System.getenv().getOrDefault("FRONTEND_ORIGIN", "http://localhost:5173"));
                Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
                server.start();
                System.out.println("SaveTheWatt Java backend: http://127.0.0.1:" + server.getPort() + "/api/health");
                System.out.println("TXT data directory: " + data.toAbsolutePath());
                System.out.println("AI reads the local config.txt; missing keys use a labelled fallback.");
            }
        } catch (Exception error) {
            System.err.println("Could not start SaveTheWatt: " + error.getClass().getSimpleName() + ". Check startup arguments and TXT files.");
            System.exit(1);
        }
    }
}

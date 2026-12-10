package savethewatt.tests;

import com.sun.net.httpserver.HttpServer;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.io.StringReader;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;
import savethewatt.console.ConsoleMenu;
import savethewatt.exception.AIServiceException;
import savethewatt.integration.AIHelper;
import savethewatt.integration.EnergyAdvisor;
import savethewatt.integration.WeatherService;
import savethewatt.server.JsonHelper;
import savethewatt.service.EnergyManager;
import savethewatt.service.FrontendService;
import savethewatt.service.ReportGenerator;
import savethewatt.storage.FileManager;

/** Exercises the exact required AI interface, real local HTTP requests, persistence and Scanner user flows. */
public final class CourseworkTest {
    private static int passed;

    /** Fails immediately with a readable scenario name. */
    private static void check(boolean condition, String name) {
        if (!condition) throw new AssertionError(name);
        passed++;
        System.out.println("PASS: " + name);
    }

    /** Expects the required checked exception rather than a generic runtime error. */
    private static void unavailable(AIHelper helper, String name) throws Exception {
        try { helper.ask("How can I save electricity?"); throw new AssertionError(name); }
        catch (AIServiceException expected) { check(!expected.getMessage().isBlank(), name); }
    }

    /** Creates shared services without live keys or network weather calls. */
    private static FrontendService ui(EnergyManager manager, AIHelper helper) {
        WeatherService weather = new WeatherService("");
        return new FrontendService(manager, new EnergyAdvisor(helper, weather, new ReportGenerator()), weather);
    }

    /** Runs normal, failure and restart paths using only temporary data and a localhost AI fixture. */
    public static void main(String[] args) throws Exception {
        Path dir = Files.createTempDirectory("savethewatt-coursework-");
        Path config = dir.resolve("config.txt");
        unavailable(new AIHelper(config), "Missing config.txt throws AIServiceException");
        Files.writeString(config, "# evaluator setup\nOPENAI_API_KEY=\nOPENAI_MODEL=test-model\n");
        unavailable(new AIHelper(config), "Empty AI key throws AIServiceException");

        final String[] request = {""}, authorization = {""};
        final int[] status = {200}, requests = {0};
        final String[] response = {""};
        HttpServer fixture = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        fixture.createContext("/responses", exchange -> {
            requests[0]++;
            authorization[0] = exchange.getRequestHeaders().getFirst("Authorization");
            request[0] = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            if (!exchange.getRequestMethod().equals("POST")) throw new AssertionError("AI must use POST.");
            byte[] bytes = response[0].getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.getResponseHeaders().set("Location", "http://127.0.0.1:" + fixture.getAddress().getPort() + "/redirected");
            exchange.sendResponseHeaders(status[0], bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        final int[] redirected = {0};
        fixture.createContext("/redirected", exchange -> { redirected[0]++; exchange.sendResponseHeaders(204, -1); exchange.close(); });
        fixture.start();
        URI endpoint = URI.create("http://127.0.0.1:" + fixture.getAddress().getPort() + "/responses");
        AIHelper helper = new AIHelper(config, endpoint);
        try {
            Files.writeString(config, "\uFEFF# evaluator settings\nOPENAI_API_KEY=fixture-key\nOPENAI_MODEL=test-model\nGOOGLE_WEATHER_API_KEY=\n");
            String answer = "Keep a full routine. Quote: \"24/7\"; newline\nবাংলা; backslash \\";
            response[0] = JsonHelper.object().put("status", "completed").put("output", JsonHelper.array()
                .add(JsonHelper.object().put("type", "reasoning"))
                .add(JsonHelper.object().put("type", "message").put("role", "assistant").put("content", JsonHelper.array()
                    .add(JsonHelper.object().put("type", "output_text").put("text", answer))
                    .add(JsonHelper.object().put("type", "output_text").put("text", " Done."))))).toString();
            String prompt = "Check \"type\": false, slash \\, newline\nবাংলা and tab\t.";
            check(helper.ask(prompt).equals(answer + " Done."), "HttpURLConnection reads multi-part Unicode and escaped AI text");
            check(authorization[0].equals("Bearer fixture-key"), "AI key is read from config.txt and sent in the authorization header");
            JsonHelper payload = JsonHelper.parse(request[0]);
            check(payload.get("input").text().equals(prompt) && payload.get("model").text().equals("test-model"), "String-built JSON preserves the exact prompt and configured model");
            check(!payload.get("store").boolOr(true), "AI request disables provider response storage");
            check(AIHelper.extractReply("{\"status\":\"completed\",\"output\":[{\"type\":\"message\",\"role\":\"assistant\",\"content\":[{\"type\":\"output_text\",\"text\":\"\\u0041\\n\\t\\\\\\\"\"}]}]}").equals("A\n\t\\\""), "String-only reply parser decodes Unicode and escaped delimiters");
            for (String bad : new String[]{"{broken", "{\"status\":\"incomplete\",\"output\":[]}", "{\"status\":\"completed\",\"output\":[]}", "{\"status\":\"completed\",\"output\":null}"}) {
                response[0] = bad;
                unavailable(helper, "Malformed or incomplete AI response uses required exception");
            }
            status[0] = 503;
            unavailable(helper, "Provider HTTP error throws AIServiceException");
            status[0] = 302;
            unavailable(helper, "Provider redirect throws AIServiceException");
            check(redirected[0] == 0, "AI authorization is never forwarded to a redirect target");
            int before = requests[0];
            Files.writeString(config, "OPENAI_API_KEY=fixture-key\nOPENAI_MODEL=bad model\n");
            unavailable(helper, "Invalid model in config.txt fails safely");
            check(requests[0] == before, "Invalid configuration does not send an AI request");
            Files.writeString(config, "OPENAI_API_KEY missing separator\n");
            unavailable(helper, "Malformed config.txt throws AIServiceException");

            Files.writeString(config, "OPENAI_API_KEY=fixture-key\nOPENAI_MODEL=test-model\n");
            status[0] = 200;
            response[0] = "{\"status\":\"completed\",\"output\":[{\"type\":\"message\",\"role\":\"assistant\",\"content\":[{\"type\":\"output_text\",\"text\":\"Review your usage days.\"}]}]}";
            EnergyManager manager = new EnergyManager(new FileManager(dir));
            FrontendService service = ui(manager, helper);
            JsonHelper live = service.advice(JsonHelper.object().put("message", "How can I save?"));
            check(live.get("source").text().equals("OPENAI"), "Useful AI output reaches the application through AIHelper.ask");
            JsonHelper stored = JsonHelper.parse(Files.readString(dir.resolve("ai_log.txt")).trim());
            check(stored.get("response").get("reply").text().equals(live.get("reply").text()), "Exact displayed AI answer is saved in ai_log.txt");
            check(!Files.readString(dir.resolve("ai_log.txt")).contains("fixture-key"), "AI reply log contains no configured API key");
            status[0] = 503;
            JsonHelper fallback = service.advice(JsonHelper.object().put("message", "How can I save?"));
            check(fallback.get("source").text().equals("RULE_BASED") && fallback.get("reply").text().contains("unavailable"), "Caught AIServiceException displays a clear useful fallback");
            service.advice(JsonHelper.object().put("message", "Give me the photo import prompt"));
            check(manager.getAiHistory().size() == 3 && manager.getAiHistory().get(2).get("response").get("prompt").text().contains("savethewatt_devices_v1"), "Fallback and photo prompt replies are logged as well");
            JsonHelper first = service.report(), second = service.report();
            Path report = dir.resolve("reports").resolve(first.get("savedReport").text());
            check(report.toString().endsWith(".txt") && Files.readString(report).equals(first.get("csvContent").text()), "Generated report is archived as a TXT file by Java");
            check(!first.get("savedReport").text().equals(second.get("savedReport").text()), "New reports preserve earlier archived files");
            EnergyManager reloaded = new EnergyManager(new FileManager(dir));
            check(reloaded.getAiHistory().size() == 3, "AI log is reloaded after application restart");
            for (int i = 0; i < 25; i++) reloaded.logAiReply(JsonHelper.object().put("reply", "Answer " + i));
            JsonHelper latest = reloaded.getAiHistory();
            check(latest.size() == 20 && latest.get(0).get("response").get("reply").text().equals("Answer 5")
                && latest.get(19).get("response").get("reply").text().equals("Answer 24"), "AI history reload uses a bounded chronological plain array");
        } finally { fixture.stop(0); }
        unavailable(helper, "Disconnected provider uses AIServiceException without crashing");

        Path consoleDir = Files.createTempDirectory("savethewatt-console-");
        EnergyManager consoleManager = new EnergyManager(new FileManager(consoleDir));
        FrontendService consoleUi = ui(consoleManager, new AIHelper(consoleDir.resolve("config.txt")));
        String script = "hello\n2026\n2\nDesk Fan\n6\nStudy\n45\n1\nn\n6\n1111100\ny\n1\n5\n6\n3\ny\n7\nA001\n60\ny\n8\nHow can I save energy?\n15\n16\n12\n1\nnot-a-date\n1\n0\n";
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (Scanner scanner = new Scanner(new StringReader(script)); PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8)) {
            new ConsoleMenu(scanner, out, consoleManager, consoleUi).run();
        }
        String console = bytes.toString(StandardCharsets.UTF_8);
        check(console.contains("Input error: Enter a whole number") && console.contains("Invalid choice"), "Scanner menu recovers from non-numeric and unknown choices");
        check(console.contains("A001 | Desk Fan") && consoleManager.getAppliances().length == 1, "Scanner menu adds and lists a real device using shared Java services");
        check(consoleManager.getAppliances()[0].getWeeklyHours()[5] == 0 && consoleManager.getUsageLogs().length == 1, "Console weekly routine and usage are stored using arrays and TXT");
        check(console.contains("Mon") && console.contains("Sun") && console.contains("Next 30 days:"), "Console shows the two-dimensional weekly table and Java forecast");
        check(console.contains("AI service is unavailable") && console.contains("TXT report saved"), "Console keeps working through AI fallback and saves a report");
        check(console.contains("Input error:") && console.endsWith("Saved TXT data will be reloaded next time." + System.lineSeparator()), "Invalid dates and normal exit do not crash the console");
        EnergyManager afterRestart = new EnergyManager(new FileManager(consoleDir));
        check(afterRestart.getAppliances().length == 1 && afterRestart.getUsageLogs().length == 1 && afterRestart.getAiHistory().size() == 2, "Console devices, usage and assistant replies survive a restart");
        ByteArrayOutputStream eof = new ByteArrayOutputStream();
        try (Scanner scanner = new Scanner(new StringReader("2\nIncomplete device\n")); PrintStream out = new PrintStream(eof, true, StandardCharsets.UTF_8)) {
            new ConsoleMenu(scanner, out, afterRestart, ui(afterRestart, new AIHelper(consoleDir.resolve("config.txt")))).run();
        }
        check(afterRestart.getAppliances().length == 1 && eof.toString(StandardCharsets.UTF_8).contains("Goodbye"), "EOF during an operation exits safely without a partly saved device");
        System.out.println("ALL " + passed + " COURSEWORK CHECKS PASSED.");
    }
}

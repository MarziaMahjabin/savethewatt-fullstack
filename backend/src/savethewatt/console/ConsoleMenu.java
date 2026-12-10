package savethewatt.console;

import java.io.IOException;
import java.io.PrintStream;
import java.time.LocalDate;
import java.util.Scanner;
import savethewatt.exception.InvalidInputException;
import savethewatt.model.Appliance;
import savethewatt.model.MeterReading;
import savethewatt.model.Room;
import savethewatt.model.UserSettings;
import savethewatt.server.JsonHelper;
import savethewatt.service.EnergyManager;
import savethewatt.service.FrontendService;

/** Scanner text interface for the household-user role; shares all business logic with the GUI. */
public final class ConsoleMenu {
    private static final String[] CATEGORIES = {"Air Conditioner", "Washing Machine", "Cooking Appliance",
        "Refrigerator", "Water Heater", "Fan", "Lights", "Custom"};
    private static final String[] DAYS = {"Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"};
    private final Scanner scanner;
    private final PrintStream output;
    private final EnergyManager manager;
    private final FrontendService ui;

    /** Accepts a Scanner and output stream so the same interactive menu can be tested with scripted input. */
    public ConsoleMenu(Scanner scanner, PrintStream output, EnergyManager manager, FrontendService ui) {
        this.scanner = scanner;
        this.output = output;
        this.manager = manager;
        this.ui = ui;
    }

    /** Repeats the menu until Exit or EOF; invalid input returns to the menu instead of crashing. */
    public void run() {
        output.println("SaveTheWatt — Household User Console");
        output.println("Track 4: Environment & Sustainability | SDG 7: Affordable and Clean Energy");
        output.println("Figures are estimates from saved schedules, not live meter measurements.");
        boolean running = true;
        while (running) {
            try {
                if (ui.dashboard().get("weeklyReview").get("due").boolOr(false)) {
                    output.println("Weekly check-in due: choose 6 or ask Watt AI to review your weekly usage.");
                }
                printMenu();
                int choice = integer("Choose an option: ");
                switch (choice) {
                    case 0 -> running = false;
                    case 1 -> listDevices();
                    case 2 -> saveDevice(false);
                    case 3 -> saveDevice(true);
                    case 4 -> removeDevice();
                    case 5 -> showPrediction();
                    case 6 -> schedule();
                    case 7 -> logUsage();
                    case 8 -> askAi();
                    case 9 -> importDevices();
                    case 10 -> settings();
                    case 11 -> rooms();
                    case 12 -> meterReadings();
                    case 13 -> simulate();
                    case 14 -> showWeather();
                    case 15 -> report();
                    case 16 -> aiHistory();
                    default -> output.println("Invalid choice. Enter a menu number from 0 to 16.");
                }
            } catch (EndOfInput error) {
                running = false;
            } catch (InvalidInputException | IllegalArgumentException | java.time.format.DateTimeParseException error) {
                output.println("Input error: " + error.getMessage());
            } catch (IOException error) {
                output.println("File error: operation could not be completed. Check the data folder's permissions.");
            }
        }
        output.println("Goodbye. Saved TXT data will be reloaded next time.");
    }

    /** Displays the available actions for the project's single household-user role. */
    private void printMenu() {
        output.println("\n1. View devices       2. Add device          3. Edit device");
        output.println("4. Delete device      5. Bill and trends     6. Weekly usage / days away");
        output.println("7. Log today's usage  8. Ask Watt AI         9. Photo-assisted import");
        output.println("10. Household settings  11. Manage rooms      12. Manual meter readings");
        output.println("13. Savings simulator   14. Weather           15. Save report");
        output.println("16. View saved AI replies   0. Exit");
    }

    /** Reads a complete line, avoiding Scanner's mixed nextInt/nextLine newline problem. */
    private String read(String prompt) {
        output.print(prompt);
        if (!scanner.hasNextLine()) throw new EndOfInput();
        return scanner.nextLine().trim();
    }

    /** Converts a typed whole number into a custom validation error when malformed. */
    private int integer(String prompt) throws InvalidInputException {
        try { return Integer.parseInt(read(prompt)); }
        catch (NumberFormatException error) { throw new InvalidInputException("Enter a whole number."); }
    }

    /** Rejects non-numeric and non-finite values before forwarding them to Java business validation. */
    private double number(String prompt) throws InvalidInputException {
        try {
            double value = Double.parseDouble(read(prompt));
            if (!Double.isFinite(value)) throw new NumberFormatException();
            return value;
        } catch (NumberFormatException error) { throw new InvalidInputException("Enter a finite number."); }
    }

    /** Uses explicit y/n confirmation before an operation changes stored household data. */
    private boolean yes(String prompt) { return read(prompt + " [y/N]: ").equalsIgnoreCase("y"); }

    /** Prints a labelled operation result returned by the same service used by React. */
    private void saved(JsonHelper result) { output.println("Saved: " + result); }

    /** Displays registered devices and their active-day hours without recalculating energy in the interface. */
    private void listDevices() throws InvalidInputException {
        JsonHelper list = ui.appliances();
        if (list.size() == 0) { output.println("No devices yet. Choose 2 or 9 to add one."); return; }
        for (int i = 0; i < list.size(); i++) {
            JsonHelper a = list.get(i);
            output.printf(java.util.Locale.ROOT, "%s | %s | %s | %.2f W x %.0f | %.2f h/active day | RM %.2f / next 30 days%s%n",
                a.get("id").text(), a.get("name").text(), a.get("room").text(), a.get("watts").number(),
                a.get("qty").number(), a.get("hours").number(), a.get("monthlyCost").number(),
                a.get("alwaysOn").boolOr(false) ? " | STAYS ON 24/7" : "");
        }
    }

    /** Adds or edits a complete device; category, wattage and essential-device rules stay in Java services. */
    private void saveDevice(boolean update) throws InvalidInputException, IOException {
        Appliance existing = null;
        if (update) { listDevices(); existing = manager.findAppliance(read("Device ID to edit: ")); }
        String name = read("Device name: ");
        for (int i = 0; i < CATEGORIES.length; i++) output.println((i + 1) + ". " + CATEGORIES[i]);
        int category = integer("Category number: ") - 1;
        if (category < 0 || category >= CATEGORIES.length) throw new InvalidInputException("Unknown category number.");
        String room = read("Room name: ");
        double watts = number("Electrical input wattage (W): ");
        int quantity = integer("Quantity: ");
        boolean continuous = Appliance.requiresContinuousPower(name, CATEGORIES[category]) || yes("Must stay powered on 24/7?");
        double hours = continuous ? 24 : number("Hours on an active day (0–24): ");
        JsonHelper week = continuous ? constantWeek(24) : activeDays(hours);
        double duty = CATEGORIES[category].equals("Air Conditioner") || Appliance.requiresContinuousPower(name, CATEGORIES[category])
            ? number("Estimated compressor duty cycle (0–1, enter 1 if unknown): ") : 1;
        JsonHelper device = JsonHelper.object().put("name", name).put("category", CATEGORIES[category]).put("room", room)
            .put("watts", watts).put("qty", quantity).put("hours", hours).put("alwaysOn", continuous)
            .put("weeklyHours", week).put("dutyCycle", duty);
        if (existing != null) device.put("id", existing.getId());
        if (yes("Save this device and weekly routine?")) saved(ui.saveAppliance(device, update));
    }

    /** Converts a Monday-first seven-character day mask such as 1111100 into a weekly schedule. */
    private JsonHelper activeDays(double hours) throws InvalidInputException {
        String mask = read("Active days Mon–Sun (7 digits, e.g. 1111100 weekdays, 0000001 Sunday): ");
        if (!mask.matches("[01]{7}")) throw new InvalidInputException("Enter exactly seven 0/1 digits, Monday first.");
        JsonHelper week = JsonHelper.array();
        for (int i = 0; i < 7; i++) week.add(mask.charAt(i) == '1' ? hours : 0);
        return week;
    }

    /** Produces seven equal daily hours, including the protected all-day schedule. */
    private JsonHelper constantWeek(double hours) {
        JsonHelper week = JsonHelper.array();
        for (int i = 0; i < 7; i++) week.add(hours);
        return week;
    }

    /** Deletes only after explicit confirmation, retaining historical usage through EnergyManager. */
    private void removeDevice() throws InvalidInputException, IOException {
        listDevices();
        String id = read("Device ID to delete: ");
        Appliance device = manager.findAppliance(id);
        if (yes("Delete " + device.getName() + "?")) { manager.deleteAppliance(id); output.println("Device deleted; history retained."); }
    }

    /** Displays the Java forecast and seven elapsed-day estimates, including schedule exceptions. */
    private void showPrediction() throws InvalidInputException {
        JsonHelper data = ui.dashboard();
        JsonHelper prediction = data.get("prediction");
        output.printf(java.util.Locale.ROOT, "Next 30 days: %.2f estimated kWh | RM %.2f estimated bill%n",
            prediction.get("estimatedMonthlyKwh").number(), prediction.get("predictedMonthlyBill").number());
        output.printf(java.util.Locale.ROOT, "Budget remaining: RM %.2f | Potential adjustable savings: RM %.2f%n",
            prediction.get("remainingBudget").number(), prediction.get("potentialSavingsRm").number());
        JsonHelper daily = data.get("trends").get("daily");
        for (int i = 0; i < daily.get("labels").size(); i++) {
            output.println(daily.get("labels").get(i).text() + ": " + daily.get("values").get(i).number() + " estimated kWh");
        }
    }

    /** Updates recurring daily hours, a dated exception, or confirms an unchanged weekly routine. */
    private void schedule() throws InvalidInputException, IOException {
        output.println(ui.scheduleReview().get("reply").text());
        showWeeklyTable();
        int action = integer("1. Edit one weekly routine  2. Add date exception  3. Confirm all routines unchanged: ");
        JsonHelper changes = JsonHelper.array(), dates = JsonHelper.array();
        if (action == 1) {
            Appliance a = manager.findAppliance(read("Device ID: "));
            JsonHelper week = JsonHelper.array();
            for (String day : DAYS) week.add(a.isAlwaysOn() ? 24 : number(day + " hours (0–24): "));
            changes.add(JsonHelper.object().put("applianceId", a.getId()).put("weeklyHours", week));
        } else if (action == 2) {
            String id = read("Device ID: ");
            dates.add(JsonHelper.object().put("applianceId", id).put("from", read("From date YYYY-MM-DD: "))
                .put("to", read("Until date YYYY-MM-DD: ")).put("hours", number("Hours per day (0 while away): ")));
        } else if (action != 3) throw new InvalidInputException("Choose 1, 2 or 3.");
        if (yes("Save weekly check-in and these changes?")) saved(ui.updateSchedule(JsonHelper.object()
            .put("changes", changes).put("dateChanges", dates).put("reviewed", true)));
    }

    /** Demonstrates a two-dimensional array and nested loops with a Monday-first usage table. */
    private void showWeeklyTable() {
        Appliance[] devices = manager.getAppliances();
        double[][] hours = new double[devices.length][7];
        for (int row = 0; row < devices.length; row++) hours[row] = devices[row].getWeeklyHours();
        output.printf("%-7s %-26s", "ID", "Device");
        for (String day : DAYS) output.printf(" %8s", day.substring(0, 3));
        output.println();
        for (int row = 0; row < devices.length; row++) {
            output.printf("%-7s %-26s", devices[row].getId(), devices[row].getName());
            for (int column = 0; column < 7; column++) output.printf(java.util.Locale.ROOT, " %8.2f", hours[row][column]);
            output.println();
        }
    }

    /** Logs an explicitly reported runtime total after confirmation, using registered power values. */
    private void logUsage() throws InvalidInputException, IOException {
        listDevices();
        String id = read("Device ID: ");
        int minutes = integer("Minutes used today (1–1440; protected devices require 1440): ");
        if (yes("Record this usage?")) saved(ui.logUsage(JsonHelper.array().add(JsonHelper.object().put("applianceId", id).put("minutes", minutes))));
    }

    /** Displays the logged assistant answer and handles the same review proposals as the web chat. */
    private void askAi() throws InvalidInputException, IOException {
        JsonHelper reply = ui.advice(JsonHelper.object().put("message", read("Message Watt AI: ")));
        output.println(reply.get("reply").textOr(""));
        String status = reply.get("status").textOr("");
        if (status.equals("photo_prompt")) output.println(reply.get("prompt").text());
        else if (status.equals("confirmation")) {
            output.println(reply.get("parsedItems"));
            if (yes("Confirm these reported usage entries?")) saved(ui.logUsage(reply.get("parsedItems")));
        } else if (status.equals("device_import")) confirmImport(reply.get("devices"));
        else if (status.equals("schedule_review")) {
            output.println("Weekly proposals: " + reply.get("scheduleChanges"));
            output.println("Date proposals: " + reply.get("dateChanges"));
            if (yes("Save these proposed schedules? (choose N, then menu 6 to edit)")) saved(ui.updateSchedule(JsonHelper.object()
                .put("changes", reply.get("scheduleChanges")).put("dateChanges", reply.get("dateChanges")).put("reviewed", true)));
        }
    }

    /** Supplies the external photo-analysis prompt and accepts a single-line JSON response for review. */
    private void importDevices() throws InvalidInputException, IOException {
        output.println(ui.photoPrompt().get("prompt").text());
        String json = read("Paste the returned device JSON on one line, or leave blank to return: ");
        if (!json.isBlank()) {
            JsonHelper preview = ui.advice(JsonHelper.object().put("message", json));
            confirmImport(preview.get("devices"));
        }
    }

    /** Shows all imported values and delegates complete-batch validation before any inventory change. */
    private void confirmImport(JsonHelper devices) throws InvalidInputException, IOException {
        output.println("Review imported devices: " + devices);
        output.println("Missing values must be filled in your JSON before importing. You can also use the web review form.");
        if (yes("Add these reviewed devices?")) saved(ui.importDevices(JsonHelper.object().put("devices", devices)));
    }

    /** Saves rate, budget and optional previous-month bill while retaining location preferences. */
    private void settings() throws InvalidInputException, IOException {
        output.println(ui.settings());
        double rate = number("Electricity rate RM/kWh: ");
        double budget = number("Monthly budget RM: ");
        String previous = read("Previous-month bill RM (blank if unknown): ");
        Double previousBill;
        try { previousBill = previous.isEmpty() ? null : Double.valueOf(previous); }
        catch (NumberFormatException error) { throw new InvalidInputException("Previous bill must be numeric or blank."); }
        JsonHelper fields = JsonHelper.object().put("ratePerKwh", rate).put("monthlyBudget", budget).put("previousMonthBill", previousBill);
        if (yes("Change location as well?")) fields.put("location", read("Location name: "))
            .put("latitude", number("Latitude: ")).put("longitude", number("Longitude: "));
        if (yes("Save household settings?")) saved(ui.saveSettings(fields, true));
    }

    /** Lists, adds, renames or deletes rooms; linked-appliance checks remain in EnergyManager. */
    private void rooms() throws InvalidInputException, IOException {
        for (Room room : manager.getRooms()) output.println(room.getId() + " | " + room.getName());
        int choice = integer("0. Return  1. Add room  2. Rename room  3. Delete room: ");
        switch (choice) {
            case 0 -> { }
            case 1 -> output.println("Added " + manager.addRoom(read("Room name: ")).getId());
            case 2 -> output.println("Renamed: " + manager.renameRoom(read("Room ID: "), read("New room name: ")).getName());
            case 3 -> { String id = read("Room ID: "); if (yes("Delete this empty room?")) manager.deleteRoom(id); }
            default -> throw new InvalidInputException("Unknown room action.");
        }
    }

    /** Manages manually typed cumulative readings; smart-meter integration remains a future feature. */
    private void meterReadings() throws InvalidInputException, IOException {
        for (MeterReading reading : manager.getReadings()) output.println(reading.getId() + " | " + reading.getDate() + " | " + reading.getReadingKwh() + " kWh");
        int choice = integer("0. Return  1. Add cumulative reading  2. Delete latest reading: ");
        if (choice == 1) {
            LocalDate date = LocalDate.parse(read("Reading date YYYY-MM-DD: "));
            double kwh = number("Cumulative meter kWh: ");
            if (yes("Save reading?")) output.println("Added reading " + manager.addReading(date, kwh).getId());
        } else if (choice == 2) {
            String id = read("Latest reading ID: ");
            if (yes("Delete latest reading?")) manager.deleteLatestReading(id);
        } else if (choice != 0) throw new InvalidInputException("Unknown reading action.");
    }

    /** Runs a hypothetical reduction while preserving the saved baseline and protected-device rules. */
    private void simulate() throws InvalidInputException {
        listDevices();
        String id = read("Adjustable device ID: ");
        double hours = number("Proposed hours per active day: ");
        output.println(ui.simulate(JsonHelper.array().add(JsonHelper.object().put("applianceId", id).put("proposedHours", hours))));
    }

    /** Displays live, cached or explicitly unavailable weather without inventing observations. */
    private void showWeather() { output.println(ui.weather()); }

    /** Archives the report in Java as TXT and prints the saved relative filename. */
    private void report() throws InvalidInputException, IOException {
        JsonHelper report = ui.report();
        output.println(report.get("csvContent").text());
        output.println("TXT report saved under data/reports/: " + report.get("savedReport").text());
    }

    /** Reloads the latest twenty persisted assistant responses after a restart. */
    private void aiHistory() throws IOException {
        JsonHelper history = manager.getAiHistory();
        if (history.size() == 0) output.println("No saved AI replies yet.");
        for (int i = 0; i < history.size(); i++) {
            JsonHelper item = history.get(i);
            output.println(item.get("timestamp").text() + " | " + item.get("response").get("reply").textOr("Photo prompt or structured assistant response"));
        }
    }

    /** Internal signal for clean termination when scripted input or the terminal closes. */
    private static final class EndOfInput extends RuntimeException { }
}

package savethewatt.storage;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDate;
import savethewatt.exception.*;
import savethewatt.model.*;

/** Human-readable pipe-separated text. No database or Java Collections. */
public class FileManager {
    private final Path directory;
    /** Initializes the FileManager object from its supplied values. */
    public FileManager(Path directory) throws IOException {
        this.directory = directory;
        Files.createDirectories(directory);
    }

    /** Appends a complete displayed assistant response as one escaped UTF-8 JSON line. */
    public synchronized void appendAiReply(savethewatt.server.JsonHelper response) throws IOException {
        String timestamp = java.time.OffsetDateTime.now(java.time.ZoneId.of("Asia/Kuala_Lumpur")).toString();
        String line = savethewatt.server.JsonHelper.object().put("timestamp", timestamp).put("response", response).toString();
        Files.writeString(directory.resolve("ai_log.txt"), line + System.lineSeparator(), StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    /** Reads the most recent twenty AI log rows into a bounded plain array and returns them in order. */
    public synchronized savethewatt.server.JsonHelper loadAiHistory() throws IOException {
        savethewatt.server.JsonHelper[] recent = new savethewatt.server.JsonHelper[20];
        int count = 0;
        try (BufferedReader reader = reader("ai_log.txt")) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                try { recent[count % recent.length] = savethewatt.server.JsonHelper.parse(line); }
                catch (IllegalArgumentException error) { throw new IOException("Invalid saved AI log row.", error); }
                count++;
            }
        }
        savethewatt.server.JsonHelper result = savethewatt.server.JsonHelper.array();
        for (int i = Math.max(0, count - recent.length); i < count; i++) result.add(recent[i % recent.length]);
        return result;
    }

    /** Saves a generated report in a TXT archive before returning its name to the interface. */
    public synchronized String saveReport(String content) throws IOException {
        Path reports = directory.resolve("reports");
        Files.createDirectories(reports);
        String filename = "energy-report-" + java.util.UUID.randomUUID() + ".txt";
        Files.writeString(reports.resolve(filename), content, StandardCharsets.UTF_8, StandardOpenOption.CREATE_NEW);
        return filename;
    }

    /** Reloads historical usage rows into a caller-provided plain array and returns the count. */
    public int loadUsage(UsageLog[] target) throws IOException {
        int count = 0;
        try (BufferedReader r = reader("usage_logs.txt")) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                capacity(count, target.length);
                String[] f = fields(line, 7);
                target[count++] = new UsageLog(f[0], f[1], f[2], LocalDate.parse(f[3]),
                    Integer.parseInt(f[4]), Double.parseDouble(f[5]), Double.parseDouble(f[6]));
            }
        }
        return count;
    }
    /** Serializes confirmed usage entries into a readable TXT file. */
    public void saveUsage(UsageLog[] values, int count) throws IOException {
        String[] lines = new String[count];
        for (int i = 0; i < count; i++) {
            UsageLog l = values[i];
            lines[i] = l.id() + "|" + l.applianceId() + "|" + l.name() + "|" + l.date() + "|" + l.minutes()
                + "|" + l.kwh() + "|" + l.cost();
        }
        write("usage_logs.txt", lines, count);
    }
    /** Opens a UTF-8 household TXT file, creating an empty file when necessary. */
    private BufferedReader reader(String name) throws IOException {
        Path path = directory.resolve(name);
        if (!Files.exists(path)) Files.createFile(path);
        return Files.newBufferedReader(path, StandardCharsets.UTF_8);
    }
    /** Writes TXT rows to a temporary file and replaces the destination atomically when supported. */
    private void write(String name, String[] lines, int count) throws IOException {
        Path target = directory.resolve(name);
        Path temp = Files.createTempFile(directory, name, ".tmp");
        try {
            try (BufferedWriter writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                for (int i = 0; i < count; i++) {
                    writer.write(lines[i]); writer.newLine();
                }
            }
            try { Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING); }
            catch (AtomicMoveNotSupportedException ex) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally { Files.deleteIfExists(temp); }
    }
    /** Splits a TXT row and validates the expected field count. */
    private String[] fields(String line, int expected) throws IOException {
        String[] values = line.split("\\|", -1);
        if (values.length != expected) throw new IOException("Invalid stored text: expected " + expected + " fields.");
        return values;
    }
    /** Rejects stored data that would overflow its bounded plain array. */
    private void capacity(int index, int max) throws IOException {
        if (index >= max) throw new IOException("Stored data exceeds array capacity.");
    }

    /** Reloads room records into a plain array and returns the stored count. */
    public int loadRooms(Room[] target) throws IOException, InvalidInputException {
        int count = 0;
        try (BufferedReader r = reader("rooms.txt")) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                capacity(count, target.length);
                String[] f = fields(line, 2);
                target[count++] = new Room(f[0], f[1]);
            }
        }
        return count;
    }
    /** Reloads appliance subtypes and weekly schedules, including supported legacy TXT rows. */
    public int loadAppliances(Appliance[] target) throws IOException, InvalidInputException {
        int count = 0;
        try (BufferedReader r = reader("appliances.txt")) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                if (line.startsWith("@")) continue;
                capacity(count, target.length);
                String[] f = line.split("\\|", -1);
                if (f.length != 8 && f.length != 9 && f.length != 12) throw new IOException("Invalid appliance record.");
                double w = Double.parseDouble(f[4]), h = Double.parseDouble(f[5]);
                int q = Integer.parseInt(f[6]);
                if (f[1].equals("REGULAR"))
                    target[count++] = new RegularAppliance(f[0], f[2], f[3], w, h, q);
                else if (f[1].equals("COOLING"))
                    target[count++] = new CoolingAppliance(f[0], f[2], f[3], w, h, q, Double.parseDouble(f[7]));
                else throw new IOException("Unknown appliance type in data file.");
                target[count-1].setCategory(f.length >= 9 ? f[8] : ("COOLING".equals(f[1]) ? "Air Conditioner" : "Custom"));
                if (f.length == 12) target[count-1].configureSchedule(Boolean.parseBoolean(f[9]),parseHours(f[11]),LocalDate.parse(f[10]));
            }
        }
        return count;
    }
    /** Reloads cumulative meter readings and validates their chronological order. */
    public int loadReadings(MeterReading[] target) throws IOException, InvalidInputException {
        int count = 0;
        try (BufferedReader r = reader("meter_readings.txt")) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                capacity(count, target.length);
                String[] f = fields(line, 3);
                MeterReading reading = new MeterReading(f[0], LocalDate.parse(f[1]), Double.parseDouble(f[2]));
                if (count > 0 && (!reading.getDate().isAfter(target[count-1].getDate())
                        || reading.getReadingKwh() < target[count-1].getReadingKwh()))
                    throw new IOException("Stored readings are out of order.");
                target[count++] = reading;
            }
        }
        return count;
    }
    /** Reloads household preferences or creates the documented defaults. */
    public UserSettings loadSettings() throws IOException, InvalidInputException {
        try (BufferedReader r = reader("settings.txt")) {
            String line = r.readLine();
            if (line != null && !line.isBlank()) {
                String[] f = line.split("\\|", -1);
                if (f.length == 5) return new UserSettings(f[0], Double.parseDouble(f[1]), Double.parseDouble(f[2]),
                        Double.parseDouble(f[3]), Double.parseDouble(f[4]));
                if (f.length != 8) throw new IOException("Invalid settings record.");
                return new UserSettings(f[0], Double.parseDouble(f[1]), Double.parseDouble(f[2]),
                        Double.parseDouble(f[3]), Double.parseDouble(f[4]), f[5].isBlank() ? null : Double.valueOf(f[5]),
                        f[6], Boolean.parseBoolean(f[7]));
            }
        }
        UserSettings settings = UserSettings.defaults();
        saveSettings(settings);
        return settings;
    }
    /** Saves the active room array and its count to TXT. */
    public void saveRooms(Room[] values, int count) throws IOException {
        String[] lines = new String[count];
        for (int i = 0; i < count; i++) lines[i] = values[i].getId() + "|" + values[i].getName();
        write("rooms.txt", lines, count);
    }
    /** Writes the legacy appliance-only TXT format for compatibility utilities. */
    public void saveAppliances(Appliance[] values, int count) throws IOException {
        String[] lines = new String[count];
        for (int i = 0; i < count; i++) {
            Appliance a = values[i];
            lines[i] = a.getId() + "|" + a.getType() + "|" + a.getName() + "|" + a.getRoomId() + "|"
                    + a.getWattage() + "|" + a.getHoursPerDay() + "|" + a.getQuantity() + "|" + a.getDutyCycle() + "|" + a.getCategory();
        }
        write("appliances.txt", lines, count);
    }
    /** Parses seven comma-separated daily-hour values from a stored weekly routine. */
    private double[] parseHours(String text) throws IOException {
        String[] parts=text.split(",",-1);
        if (parts.length != 7) throw new IOException("Invalid stored weekly hours.");
        double[] hours=new double[7];
        for(int i=0;i<7;i++) hours[i]=Double.parseDouble(parts[i]);
        return hours;
    }
    /** Serializes a Monday-first seven-value weekly-hours array. */
    private String hoursText(double[] hours) {
        StringBuilder out=new StringBuilder();
        for(int i=0;i<7;i++) { if(i>0) out.append(','); out.append(hours[i]); }
        return out.toString();
    }
    /** Reloads dated power and schedule snapshots from the inventory TXT file. */
    public int loadPlans(UsagePlan[] target) throws IOException, InvalidInputException {
        int count=0;
        try(BufferedReader r=reader("appliances.txt")) {
            String line;
            while((line=r.readLine())!=null) if(line.startsWith("@PLAN|")) {
                capacity(count,target.length); String[] f=fields(line,10);
                target[count++]=new UsagePlan(f[1],LocalDate.parse(f[2]),Double.parseDouble(f[3]),Integer.parseInt(f[4]),
                    Double.parseDouble(f[5]),Boolean.parseBoolean(f[6]),Boolean.parseBoolean(f[7]),parseHours(f[8]));
            }
        }
        return count;
    }
    /** Reloads individual date exceptions, including explicit zero-hour days. */
    public int loadOverrides(UsageOverride[] target) throws IOException, InvalidInputException {
        int count=0;
        try(BufferedReader r=reader("appliances.txt")) {
            String line;
            while((line=r.readLine())!=null) if(line.startsWith("@OVERRIDE|")) {
                capacity(count,target.length); String[] f=fields(line,4);
                target[count++]=UsageOverride.checked(f[1],LocalDate.parse(f[2]),Double.parseDouble(f[3]));
            }
        }
        return count;
    }
    /** Reads the most recent confirmed weekly check-in date. */
    public LocalDate loadReview() throws IOException {
        try(BufferedReader r=reader("appliances.txt")) {
            String line;
            while((line=r.readLine())!=null) if(line.startsWith("@REVIEW|")) return LocalDate.parse(fields(line,2)[1]);
        }
        return null;
    }
    /** One atomic TXT write keeps inventory, dated history, exceptions and review date consistent. */
    public void saveInventory(Appliance[] values,int count,UsagePlan[] plans,int planCount,
                              UsageOverride[] overrides,int overrideCount,LocalDate reviewed) throws IOException {
        String[] lines=new String[count+planCount+overrideCount+(reviewed==null?0:1)];
        int n=0;
        for(int i=0;i<count;i++) {
            Appliance a=values[i];
            lines[n++]=a.getId()+"|"+a.getType()+"|"+a.getName()+"|"+a.getRoomId()+"|"+a.getWattage()+"|"
                +a.getHoursPerDay()+"|"+a.getQuantity()+"|"+a.getDutyCycle()+"|"+a.getCategory()+"|"+a.isAlwaysOn()
                +"|"+a.getCreatedOn()+"|"+hoursText(a.getWeeklyHours());
        }
        for(int i=0;i<planCount;i++) {
            UsagePlan p=plans[i];
            lines[n++]="@PLAN|"+p.getApplianceId()+"|"+p.getEffectiveFrom()+"|"+p.getWatts()+"|"+p.getQuantity()
                +"|"+p.getDutyCycle()+"|"+p.isAlwaysOn()+"|"+p.isActive()+"|"+hoursText(p.getWeeklyHours())+"|v1";
        }
        for(int i=0;i<overrideCount;i++) {
            UsageOverride o=overrides[i]; lines[n++]="@OVERRIDE|"+o.applianceId()+"|"+o.date()+"|"+o.hours();
        }
        if(reviewed!=null) lines[n++]="@REVIEW|"+reviewed;
        write("appliances.txt",lines,n);
    }
    /** Saves the active cumulative-reading array to TXT. */
    public void saveReadings(MeterReading[] values, int count) throws IOException {
        String[] lines = new String[count];
        for (int i = 0; i < count; i++) {
            MeterReading r = values[i];
            lines[i] = r.getId() + "|" + r.getDate() + "|" + r.getReadingKwh();
        }
        write("meter_readings.txt", lines, count);
    }
    /** Validates and persists preferences while retaining omitted location settings. */
    public void saveSettings(UserSettings s) throws IOException {
        String line = s.getLocation() + "|" + s.getLatitude() + "|" + s.getLongitude() + "|"
                + s.getElectricityRate() + "|" + s.getMonthlyBudget() + "|" +
                (s.getPreviousMonthBill() == null ? "" : s.getPreviousMonthBill()) + "|" + s.getBillingPeriod() + "|" + s.isOnboardingCompleted();
        write("settings.txt", new String[]{line}, 1);
    }
}

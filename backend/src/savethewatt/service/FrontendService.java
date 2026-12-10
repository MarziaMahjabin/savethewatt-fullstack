package savethewatt.service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import java.util.regex.*;
import savethewatt.exception.*;
import savethewatt.integration.*;
import savethewatt.model.*;
import savethewatt.server.JsonHelper;

/** React API contract. All validation, estimates, persistence and parsing stay in Java. */
public final class FrontendService {
    private final EnergyManager manager;
    private final EnergyAdvisor advisor;
    private final WeatherService weather;
    private final ScheduleService schedules;
    private final DeviceImportService imports;
    private static final int DAYS = 30;


    /** Initializes the FrontendService object from its supplied values. */
    public FrontendService(EnergyManager manager, EnergyAdvisor advisor, WeatherService weather) {
        this.manager = manager; this.advisor = advisor; this.weather = weather;
        schedules=new ScheduleService(manager); imports=new DeviceImportService(manager);
    }
    /** Rounds a display value to two decimal places after calculation. */
    private static double round(double n) { return Math.round(n * 100.0) / 100.0; }
    /** Returns the current Malaysian date from the configured application clock. */
    private LocalDate today() { return manager.today(); }
    /** Reads the validated household electricity rate. */
    private double rate() { return manager.getSettings().getElectricityRate(); }
    /** Converts device power, quantity, duty cycle and hours into estimated kWh. */
    private double kwh(Appliance a, double hours) {
        return a.getWattage() * a.getQuantity() * a.getDutyCycle() * hours / 1000;
    }
    /** Builds the current preferences for the web interface. */
    public JsonHelper settings() {
        UserSettings s = manager.getSettings();
        return JsonHelper.object().put("ratePerKwh", s.getElectricityRate()).put("monthlyBudget", s.getMonthlyBudget())
            .put("previousMonthBill", s.getPreviousMonthBill()).put("billingPeriod", s.getBillingPeriod())
            .put("trackingMethod", "Manual Tracking").put("onboardingCompleted", s.isOnboardingCompleted())
            .put("location", s.getLocation()).put("latitude", s.getLatitude()).put("longitude", s.getLongitude());
    }
    /** Validates and persists preferences while retaining omitted location settings. */
    public JsonHelper saveSettings(JsonHelper b, boolean complete) throws InvalidInputException, IOException {
        UserSettings old = manager.getSettings();
        String method = b.get("trackingMethod").textOr("manual");
        if (!"manual".equalsIgnoreCase(method) && !"Manual Tracking".equalsIgnoreCase(method)) throw new InvalidInputException("Only manual tracking is available.");
        UserSettings s = new UserSettings(b.get("location").textOr(old.getLocation()),
            b.get("latitude").numberOr(old.getLatitude()), b.get("longitude").numberOr(old.getLongitude()),
            b.get("ratePerKwh").number(), b.get("monthlyBudget").number(),
            b.get("previousMonthBill").nullableNumber(), b.get("billingPeriod").textOr(old.getBillingPeriod()),
            complete || old.isOnboardingCompleted());
        manager.updateSettings(s);
        return settings();
    }
    /** Finds an existing room by name or creates a validated room when needed. */
    private Room room(String name) throws IOException, InvalidInputException {
        if (name.isBlank()) name = "Other";
        for (Room room : manager.getRooms()) if (room.getName().equalsIgnoreCase(name)) return room;
        return manager.addRoom(name);
    }
    /** Validates a complete device and weekly routine before committing it to TXT. */
    public JsonHelper saveAppliance(JsonHelper b, boolean update) throws InvalidInputException, IOException {
        String id=update?b.get("id").text():manager.newApplianceId(0);
        Appliance old=update?manager.findAppliance(id):null;
        if(old!=null) {
            if(b.get("alwaysOn").isNull()) b.put("alwaysOn",old.isAlwaysOn());
            if(b.get("dutyCycle").isNull()) b.put("dutyCycle",old.getDutyCycle());
            boolean sameWeek=true;
            JsonHelper supplied=b.get("weeklyHours"); double[] original=old.getWeeklyHours();
            if(supplied.isArray() && supplied.size()==7) {
                for(int i=0;i<7;i++) if(supplied.get(i).number()!=original[i]) sameWeek=false;
            } else if(!supplied.isNull()) sameWeek=false;
            if(supplied.isNull() || (sameWeek && b.get("hours").number()!=old.getHoursPerDay())) {
                double[] week=old.getWeeklyHours(); double h=b.get("hours").number();
                JsonHelper hours=JsonHelper.array();
                for(double value:week) hours.add(value>0?h:0);
                b.put("weeklyHours",hours);
            }
        }
        // Check the complete input before creating a room or writing data.
        DeviceImportService.checked(b,id,"pending",old==null?today():old.getCreatedOn());
        String roomName=new Room("check",b.get("room").textOr("Other")).getName();
        Appliance a=DeviceImportService.checked(b,id,room(roomName).getId(),old==null?today():old.getCreatedOn());
        manager.commitDevices(new Appliance[]{a},new UsageOverride[0],false);
        return appliance(a);
    }
    /** Returns and logs the portable prompt used with external device photos. */
    public JsonHelper photoPrompt() throws IOException {
        JsonHelper reply = JsonHelper.object().put("prompt", DeviceImportService.prompt());
        manager.logAiReply(reply);
        return reply;
    }
    /** Commits the reviewed imported-device batch through Java validation. */
    public JsonHelper importDevices(JsonHelper b) throws InvalidInputException,IOException { return imports.commit(b.get("devices")); }
    /** Saves a reviewed weekly routine and any dated exceptions through ScheduleService. */
    public JsonHelper updateSchedule(JsonHelper b) throws InvalidInputException,IOException { return schedules.commit(b); }
    /** Returns and logs the editable household weekly-check-in proposal. */
    public JsonHelper scheduleReview() throws IOException {
        JsonHelper reply = schedules.review();
        manager.logAiReply(reply);
        return reply;
    }
    /** Builds one device summary from the Java forecast, including continuous-power protection. */
    private JsonHelper appliance(Appliance a) throws InvalidInputException {
        double energy = manager.forecastEnergy(a.getId(),DAYS);
        return JsonHelper.object().put("id", a.getId()).put("name", a.getName()).put("category",a.getCategory())
            .put("room",manager.findRoom(a.getRoomId()).getName()).put("watts",a.getWattage())
            .put("qty",a.getQuantity()).put("hours",a.getHoursPerDay()).put("dutyCycle",a.getDutyCycle())
            .put("monthlyKwh", round(energy)).put("monthlyCost", round(energy*rate()))
            .put("potentialSavingsRm", a.isAlwaysOn() || a.getHoursPerDay() == 0 ? 0 : round(energy*rate()*0.25))
            .put("alwaysOn",a.isAlwaysOn()).put("weeklyHours",schedules.device(a).get("weeklyHours"))
            .put("createdOn",a.getCreatedOn().toString());
    }
    /** Builds summaries for every active appliance using a plain array loop. */
    public JsonHelper appliances() throws InvalidInputException {
        JsonHelper result = JsonHelper.array();
        for (Appliance a : manager.getAppliances()) result.add(appliance(a));
        return result;
    }
    /** Aggregates the next thirty dates into household bill, budget and room estimates. */
    public JsonHelper prediction() throws InvalidInputException {
        double energy = 0, saving = 0, max = 0;
        Appliance highest = null;
        for (Appliance a : manager.getAppliances()) {
            double thisKwh = manager.forecastEnergy(a.getId(),DAYS);
            energy += thisKwh;
            if (!a.isAlwaysOn() && a.getHoursPerDay() > 0) saving += thisKwh*0.25;
            if (thisKwh > max) { max = thisKwh; highest = a; }
        }
        double bill = energy * rate(), budget = manager.getSettings().getMonthlyBudget();
        Double previousBill = manager.getSettings().getPreviousMonthBill();
        Long previousBillReductionPercent = previousBill != null && previousBill > 0
            ? Math.round(100 * (previousBill - bill) / previousBill) : null;
        BudgetWarning warning = new BudgetWarning();
        JsonHelper rooms = JsonHelper.array();
        for (Room r : manager.getRooms()) {
            double re = 0;
            for (Appliance a : manager.getAppliances()) if (a.getRoomId().equals(r.getId())) re += manager.forecastEnergy(a.getId(),DAYS);
            if (re > 0) rooms.add(JsonHelper.object().put("room",r.getName()).put("kwh",round(re))
                .put("cost",round(re*rate())).put("sharePct",Math.round(100*re/energy)));
        }
        return JsonHelper.object().put("isEstimate",true).put("predictedMonthlyBill",round(bill))
            .put("estimatedMonthlyKwh",round(energy)).put("dailyAverageKwh",round(energy/DAYS))
            .put("budgetUsedPercent",Math.round(100*bill/budget))
            .put("budgetStatus",warning.status(bill,budget)).put("remainingBudget",round(warning.remaining(bill,budget)))
            .put("previousBillReductionPercent",previousBillReductionPercent)
            .put("potentialSavingsRm",round(saving*rate())).put("potentialSavingsKwh",round(saving))
            .put("highestAppliance",highest == null ? null : appliance(highest)).put("appliances",appliances())
            .put("roomBreakdown",rooms).put("estimateNote","Next 30 days from saved weekly schedules and date exceptions; estimated, not meter readings.");
    }
    /** Combines current settings, forecasts, usage history and schedule-derived chart data. */
    public JsonHelper dashboard() throws InvalidInputException {
        JsonHelper recent = JsonHelper.array();
        UsageLog[] logs = manager.getUsageLogs();
        for (int i = logs.length-1; i >= Math.max(0, logs.length-8); i--) {
            UsageLog l = logs[i];
            recent.add(JsonHelper.object().put("id",l.id()).put("applianceId",l.applianceId()).put("applianceName",l.name())
                .put("dateLabel",l.date().equals(today()) ? "Today" : l.date().toString()).put("durationMinutes",l.minutes())
                .put("durationLabel",l.minutes() >= 60 ? round(l.minutes()/60.0)+" hrs logged" : l.minutes()+" mins")
                .put("kwh",round(l.kwh())).put("cost",round(l.cost())));
        }
        JsonHelper history = JsonHelper.array();
        Double previous = manager.getSettings().getPreviousMonthBill();
        if (previous != null) history.add(JsonHelper.object().put("month",today().minusMonths(1).format(DateTimeFormatter.ofPattern("MMM",Locale.ENGLISH)))
            .put("estimatedBill",previous));
        return JsonHelper.object().put("settings",settings()).put("prediction",prediction()).put("usageLogs",recent)
            .put("weeklyReview",schedules.reviewState()).put("dateOverrides",dateOverrides())
            .put("historicalSpending",history).put("currentMonth", today().format(DateTimeFormatter.ofPattern("MMM",Locale.ENGLISH))+" (Est)")
            .put("trends",JsonHelper.object().put("daily",trend("daily",7)).put("weekly",trend("weekly",4))
                .put("monthly",trend("monthly",6)));
    }
    /** Returns saved future date exceptions for the household. */
    private JsonHelper dateOverrides() {
        JsonHelper out=JsonHelper.array();
        for(UsageOverride o:manager.getOverrides()) if(!o.date().isBefore(today())) out.add(JsonHelper.object()
            .put("applianceId",o.applianceId()).put("date",o.date().toString()).put("hours",o.hours()));
        return out;
    }
    /** Builds elapsed-day, week or month chart buckets from dated plans and logged overrides. */
    private JsonHelper trend(String mode, int count) {
        JsonHelper labels=JsonHelper.array(), values=JsonHelper.array();
        LocalDate now=today(); String[] ids=manager.trackedIds();
        for(int i=count-1;i>=0;i--) {
            LocalDate start,end;
            if(mode.equals("daily")) { start=now.minusDays(i); end=start.plusDays(1); }
            else if(mode.equals("weekly")) { end=now.plusDays(1).minusWeeks(i); start=end.minusWeeks(1); }
            else { start=now.withDayOfMonth(1).minusMonths(i); end=start.plusMonths(1); }
            if(end.isAfter(now.plusDays(1))) end=now.plusDays(1);
            double sum=0;
            for(LocalDate date=start;date.isBefore(end);date=date.plusDays(1)) sum+=manager.dailyEnergy(date,ids);
            labels.add(start.format(DateTimeFormatter.ofPattern(mode.equals("monthly")?"MMM":"d MMM",Locale.ENGLISH)));
            values.add(round(sum));
        }
        return JsonHelper.object().put("labels",labels).put("values",values).put("source","SCHEDULE_WITH_LOGGED_OVERRIDES")
            .put("note","Scheduled estimates since tracking began. Logged device totals replace the schedule; date exceptions take priority. Current month is to date.");
    }
    /** Validates confirmed durations and prevents daily totals above twenty-four hours. */
    public JsonHelper logUsage(JsonHelper entries) throws InvalidInputException, IOException {
        if (!entries.isArray() || entries.size()==0 || entries.size()>100) throw new InvalidInputException("Provide 1–100 usage entries.");
        UsageLog[] batch = new UsageLog[entries.size()];
        UsageLog[] previous = manager.getUsageLogs();
        double energy = 0, cost = 0; LocalDate date = today();
        for (int i=0; i<batch.length; i++) {
            JsonHelper e=entries.get(i);
            Appliance a=manager.findAppliance(e.get("applianceId").text());
            int minutes=e.get("minutes").integer(), todayMinutes=0;
            if(a.isAlwaysOn() && minutes!=1440) throw new InvalidInputException(a.getName()+" must remain on 24/7. Log a full day or leave its schedule unchanged.");
            if (minutes <= 0 || minutes > 1440) throw new InvalidInputException("Duration must be 1–1440 minutes.");
            for (UsageLog l : previous) if (l.date().equals(date) && l.applianceId().equals(a.getId())) todayMinutes += l.minutes();
            for (int j=0;j<i;j++) if(batch[j].applianceId().equals(a.getId())) todayMinutes += batch[j].minutes();
            if (todayMinutes+minutes>1440) throw new InvalidInputException("Total daily usage cannot exceed 24 hours for "+a.getName()+".");
            double k=kwh(a,minutes/60.0);
            batch[i]=new UsageLog(UUID.randomUUID().toString(),a.getId(),a.getName(),date,minutes,k,k*rate());
            energy+=k; cost+=k*rate();
        }
        manager.appendUsage(batch);
        return JsonHelper.object().put("totalKwh",round(energy)).put("totalCost",round(cost));
    }
    /** Calculates hypothetical active-day changes without saving or reducing protected devices. */
    public JsonHelper simulate(JsonHelper adjustments) throws InvalidInputException {
        if (!adjustments.isArray() || adjustments.size()>100) throw new InvalidInputException("Invalid adjustments.");
        String[] ids = new String[adjustments.size()];
        double[] hours = new double[ids.length];
        for (int i=0;i<ids.length;i++) {
            ids[i]=adjustments.get(i).get("applianceId").text();
            Appliance checked=manager.findAppliance(ids[i]); hours[i]=adjustments.get(i).get("proposedHours").number();
            if(checked.isAlwaysOn() && hours[i]!=24) throw new InvalidInputException(checked.getName()+" must remain on 24/7 and cannot be reduced.");
            if (hours[i]<0 || hours[i]>24) throw new InvalidInputException("Proposed hours must be 0–24.");
            for(int j=0;j<i;j++) if(ids[j].equals(ids[i])) throw new InvalidInputException("Duplicate appliance adjustment.");
        }
        double baseline=0, proposed=0;
        LocalDate start = today();
        for(Appliance a:manager.getAppliances()) {
            double h=a.getHoursPerDay();
            for(int i=0;i<ids.length;i++) if(ids[i].equals(a.getId())) h=hours[i];
            for(int day=0;day<DAYS;day++) {
                LocalDate date = start.plusDays(day);
                UsagePlan plan = manager.planFor(a.getId(), date);
                if (plan == null || !plan.isActive()) continue;
                double original = manager.plannedHours(a.getId(), date);
                double adjusted = a.isAlwaysOn() || a.getHoursPerDay() == 0
                    ? original : Math.min(24, original * h / a.getHoursPerDay());
                baseline += plan.energy(original);
                proposed += plan.energy(adjusted);
            }
        }
        return JsonHelper.object().put("currentBill",round(baseline*rate())).put("proposedBill",round(proposed*rate()))
            .put("monthlySavingsRm",round((baseline-proposed)*rate())).put("energySavedKwh",round(baseline-proposed));
    }
    private static final Pattern DURATION=Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(hours?|hrs?|h|minutes?|mins?|m)\\b",Pattern.CASE_INSENSITIVE);
    /** Returns supported category aliases for deterministic device matching. */
    private String[] aliases(Appliance a) {
        return switch(a.getCategory()) {
            case "Air Conditioner" -> new String[]{"ac","air conditioner","air con"};
            case "Washing Machine" -> new String[]{"washer","washing machine","laundry"};
            case "Cooking Appliance" -> new String[]{"rice cooker","oven","cooker","stove"};
            case "Refrigerator" -> new String[]{"fridge","refrigerator"};
            case "Water Heater" -> new String[]{"heater","water heater"};
            case "Fan" -> new String[]{"fan"};
            case "Lights" -> new String[]{"light","lights"};
            default -> new String[0];
        };
    }
    /** Matches a device phrase at word boundaries instead of inside unrelated words. */
    private boolean contains(String s,String phrase) { return Pattern.compile("(?<![a-z0-9])"+Pattern.quote(phrase.toLowerCase(Locale.ROOT))+"(?![a-z0-9])").matcher(s).find(); }
    /** Finds an unambiguous registered device by name or supported alias. */
    private Appliance match(String part) throws InvalidInputException {
        Appliance exact=null, alias=null; int matches=0;
        for(Appliance a:manager.getAppliances()) if(contains(part,a.getName())) {
            if(exact!=null) return null;
            exact=a;
        }
        if(exact!=null) return exact;
        for(Appliance a:manager.getAppliances()) {
            boolean matched=false;
            for(String word:aliases(a)) if(contains(part,word)) matched=true;
            if(matched) { alias=a; matches++; }
        }
        return matches==1?alias:null;
    }
    /** Logs all assistant output, including offline advice and structured proposals, before display. */
    public JsonHelper advice(JsonHelper b) throws InvalidInputException, IOException {
        JsonHelper reply = buildAdvice(b);
        manager.logAiReply(reply);
        return reply;
    }

    /** Parses a request into a read-only proposal or delegates advice to the shared AI helper. */
    private JsonHelper buildAdvice(JsonHelper b) throws InvalidInputException {
        String message=b.get("message").text().trim(), lower=message.toLowerCase(Locale.ROOT);
        if(message.isBlank() || message.length()>60000) throw new InvalidInputException("Enter a message of 1–60000 characters.");
        if(lower.startsWith("{") || lower.startsWith("```")) return imports.previewText(message);
        if(lower.matches("(?s).*\\b(photo|photos|picture|pictures|device import|import devices)\\b.*") && (lower.contains("prompt") || lower.contains("import")))
            return JsonHelper.object().put("status","photo_prompt").put("reply","Photograph each device and its power label clearly. Use this prompt with your photos in ChatGPT, Gemini, Claude or another image-capable AI, then paste its JSON response here.")
                .put("prompt",DeviceImportService.prompt());
        JsonHelper schedule=schedules.parse(message);
        if(schedule!=null) return schedule;
        // Only explicitly reported usage is eligible for a confirmation proposal.
        if (Pattern.compile("\\b(used|ran|logged|log|record|switched on)\\b").matcher(lower).find()
            && !lower.contains("?") && !lower.startsWith("how") && !lower.startsWith("what")) {
            Matcher m=DURATION.matcher(lower);
            JsonHelper items=JsonHelper.array(); int start=0;
            while(m.find()) {
                Appliance a=match(lower.substring(start,m.start()));
                long mins=Math.round(Double.parseDouble(m.group(1))*(m.group(2).startsWith("h")?60:1));
                if(a==null || mins<1 || mins>1440) return clarification();
                if(a.isAlwaysOn() && mins!=1440) return JsonHelper.object().put("status","clarification").put("reply",a.getName()+" must stay powered on 24/7. Its daily schedule already includes a full day; nothing was changed.");
                double k=kwh(a,mins/60.0);
                items.add(JsonHelper.object().put("applianceId",a.getId()).put("name",a.getName())
                    .put("category",a.getCategory()).put("watts",a.getWattage()).put("qty",a.getQuantity())
                    .put("minutes",mins).put("dutyCycle",a.getDutyCycle()).put("kwh",round(k)).put("cost",round(k*rate())));
                start=m.end();
            }
            if(items.size()>0) return JsonHelper.object().put("status","confirmation")
                .put("reply","I matched these registered appliances. Verify each duration and confirm before saving.").put("parsedItems",items);
            return clarification();
        }
        for(Appliance a:manager.getAppliances()) if(a.isAlwaysOn() && (contains(lower,a.getName())
            || (a.getCategory().equals("Refrigerator") && (contains(lower,"fridge") || contains(lower,"refrigerator"))))
            && Pattern.compile("\\b(reduc\\w*|less|off|unplug|short\\w*|cut|hours?)\\b").matcher(lower).find())
            return JsonHelper.object().put("status","advice").put("source","RULE_BASED").put("reply",a.getName()+" must stay on 24/7, including while you are away. Keep its schedule at 24 hours every day. Check maintenance and efficient settings instead of reducing powered hours.");
        JsonHelper result=advisor.ask(manager,message,b.get("history"));
        return result.put("status", "OPENAI".equals(result.get("source").textOr(""))?"advice":"offline");
    }
    /** Returns a clear request for precise device names and durations without saving data. */
    private JsonHelper clarification() {
        return JsonHelper.object().put("status","clarification").put("reply",
            "Please name each registered appliance and duration, e.g. 'I used Living Room AC for 2 hours'. If several devices match, use the full device name. Nothing was saved.");
    }
    /** Reads the location-aware external weather state through the shared weather service. */
    public JsonHelper weather() {
        UserSettings s=manager.getSettings();
        return WeatherService.toJson(weather.getWeather(s),s.getLocation());
    }
    /** Escapes CSV text and neutralizes spreadsheet formula prefixes. */
    private String csv(String value) {
        if (!value.isEmpty() && "=+-@".indexOf(value.charAt(0))>=0) value="'"+value;
        return "\""+value.replace("\"","\"\"")+"\"";
    }
    /** Serializes seven weekday-hour values in Monday-first order. */
    private String scheduleCsv(Appliance a) {
        StringBuilder out=new StringBuilder(); double[] hours=a.getWeeklyHours();
        for(int i=0;i<7;i++) { if(i>0) out.append(','); out.append(hours[i]); } return out.toString();
    }
    /** Builds the generated household report and any required persistent archive. */
    public JsonHelper report() throws InvalidInputException, IOException {
        StringBuilder out=new StringBuilder("Appliance,Category,Room,Wattage(W),Quantity,HoursPerDay,EstMonthlyKwh,EstMonthlyCost(RM),AlwaysOn,MonHours,TueHours,WedHours,ThuHours,FriHours,SatHours,SunHours\n");
        for(Appliance a:manager.getAppliances()) out.append(csv(a.getName())).append(',').append(csv(a.getCategory())).append(',')
            .append(csv(manager.findRoom(a.getRoomId()).getName())).append(',').append(a.getWattage()).append(',').append(a.getQuantity())
            .append(',').append(a.getHoursPerDay()).append(',').append(round(manager.forecastEnergy(a.getId(),DAYS))).append(',')
            .append(round(manager.forecastEnergy(a.getId(),DAYS)*rate())).append(',').append(a.isAlwaysOn())
            .append(',').append(scheduleCsv(a)).append('\n');
        out.append("\nLogged date,Appliance,Minutes,Estimated kWh,Estimated RM\n");
        for(UsageLog l:manager.getUsageLogs()) out.append(l.date()).append(',').append(csv(l.name())).append(',').append(l.minutes())
            .append(',').append(round(l.kwh())).append(',').append(round(l.cost())).append('\n');
        String savedReport = manager.saveReport(out.toString());
        return JsonHelper.object().put("filename","SaveTheWatt_Energy_Report.csv").put("csvContent",out.toString())
            .put("savedReport", savedReport);
    }
}

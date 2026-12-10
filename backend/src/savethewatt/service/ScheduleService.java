package savethewatt.service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.regex.*;
import savethewatt.model.*;
import savethewatt.exception.*;
import savethewatt.server.JsonHelper;

/** Deterministic weekly check-ins and chat edits; arrays and TXT only. */
public final class ScheduleService {
    private final EnergyManager manager;
    /** Initializes the ScheduleService object from its supplied values. */
    public ScheduleService(EnergyManager manager) { this.manager=manager; }
    /** Determines whether the seven-day household review is due without erasing the saved routine. */
    public JsonHelper reviewState() {
        LocalDate last=manager.getLastReviewed();
        boolean due=manager.getAppliances().length>0 && (last==null || !manager.today().isBefore(last.plusDays(7)));
        return JsonHelper.object().put("due",due).put("lastReviewed",last==null?null:last.toString())
            .put("nextReview",last==null?manager.today().toString():last.plusDays(7).toString())
            .put("message","Review this week's washing days, cooking days and time away. Your current schedule continues until you update it.");
    }
    /** Builds the editable weekly-hours representation for one registered device. */
    public JsonHelper device(Appliance a) {
        JsonHelper week=JsonHelper.array(); for(double h:a.getWeeklyHours()) week.add(h);
        return JsonHelper.object().put("applianceId",a.getId()).put("name",a.getName()).put("alwaysOn",a.isAlwaysOn()).put("weeklyHours",week);
    }
    /** Creates a read-only weekly check-in proposal for the active devices. */
    public JsonHelper review() {
        JsonHelper devices=JsonHelper.array(); for(Appliance a:manager.getAppliances()) devices.add(device(a));
        if(devices.size()==0) return JsonHelper.object().put("status","advice").put("reply","Add devices first, or ask for the photo import prompt.");
        return JsonHelper.object().put("status","schedule_review").put("reply","Check the hours for Monday to Sunday. Set unused days to 0. You can add a date range for time away. Saving confirms your weekly check-in; recurring changes start today.")
            .put("scheduleChanges",devices).put("dateChanges",JsonHelper.array()).put("existingDateChanges",upcoming());
    }
    /** Groups future date exceptions for a readable weekly-review summary. */
    private JsonHelper upcoming() {
        JsonHelper out=JsonHelper.array();
        for(Appliance a:manager.getAppliances()) {
            UsageOverride[] all=manager.getOverrides();
            // Group consecutive future dates with the same hours to keep chat readable.
            LocalDate start=null,end=null; double hours=-1;
            for(LocalDate d=manager.today();!d.isAfter(manager.today().plusDays(366));d=d.plusDays(1)) {
                Double h=null;
                for(UsageOverride o:all) if(o.applianceId().equals(a.getId()) && o.date().equals(d)) h=o.hours();
                if(start!=null && (h==null || h!=hours)) { out.add(JsonHelper.object().put("name",a.getName()).put("from",start.toString()).put("to",end.toString()).put("hours",hours)); start=null; }
                if(h!=null) { if(start==null) { start=d; hours=h; } end=d; }
            }
            if(start!=null) out.add(JsonHelper.object().put("name",a.getName()).put("from",start.toString()).put("to",end.toString()).put("hours",hours));
        }
        return out;
    }
    /** Validates the whole reviewed batch before committing inventory or schedule changes. */
    public JsonHelper commit(JsonHelper b) throws InvalidInputException,IOException {
        JsonHelper changes=b.get("changes"), dates=b.get("dateChanges");
        if(!changes.isArray() || changes.size()>100 || (!dates.isNull() && !dates.isArray()) || dates.size()>100)
            throw new InvalidInputException("Invalid schedule update.");
        boolean reviewed=b.get("reviewed").boolOr(false);
        if(changes.size()==0 && dates.size()==0 && !reviewed) throw new InvalidInputException("No schedule changes provided.");
        Appliance[] replacements=new Appliance[changes.size()];
        for(int i=0;i<changes.size();i++) {
            JsonHelper item=changes.get(i); Appliance old=manager.findAppliance(item.get("applianceId").text());
            double[] week=DeviceImportService.weeklyHours(item,old.getHoursPerDay(),old.isAlwaysOn());
            double max=0; for(double h:week) max=Math.max(max,h);
            Appliance a=old.getType().equals("COOLING")?new CoolingAppliance(old.getId(),old.getName(),old.getRoomId(),old.getWattage(),max,old.getQuantity(),old.getDutyCycle())
                :new RegularAppliance(old.getId(),old.getName(),old.getRoomId(),old.getWattage(),max,old.getQuantity());
            a.setCategory(old.getCategory()); a.configureSchedule(old.isAlwaysOn(),week,old.getCreatedOn()); replacements[i]=a;
        }
        UsageOverride[] exceptions=new UsageOverride[10000]; int count=0;
        for(int i=0;i<dates.size();i++) {
            JsonHelper d=dates.get(i); Appliance a=manager.findAppliance(d.get("applianceId").text());
            LocalDate from=LocalDate.parse(d.get("from").text()), to=LocalDate.parse(d.get("to").textOr(from.toString()));
            long days=ChronoUnit.DAYS.between(from,to)+1;
            if(days<1 || days>366 || from.isBefore(manager.today().minusDays(366)) || to.isAfter(manager.today().plusDays(366)))
                throw new InvalidInputException("Date exceptions must cover 1–366 days within a year of today.");
            double hours=d.get("hours").number();
            if(count+days>exceptions.length) throw new StorageFullException("Too many date exceptions.");
            for(LocalDate date=from;!date.isAfter(to);date=date.plusDays(1)) exceptions[count++]=UsageOverride.checked(a.getId(),date,hours);
        }
        UsageOverride[] batch=new UsageOverride[count]; System.arraycopy(exceptions,0,batch,0,count);
        manager.commitDevices(replacements,batch,reviewed);
        return JsonHelper.object().put("updatedCount",changes.size()).put("exceptionCount",count).put("weeklyReview",reviewState());
    }
    /** Finds an unambiguous registered device by name or supported alias. */
    private Appliance match(String text) {
        String lower=text.toLowerCase(Locale.ROOT); Appliance exact=null,alias=null; int aliases=0;
        for(Appliance a:manager.getAppliances()) if(lower.contains(a.getName().toLowerCase(Locale.ROOT))) { if(exact!=null) return null; exact=a; }
        if(exact!=null) return exact;
        for(Appliance a:manager.getAppliances()) {
            String pattern=switch(a.getCategory()) {
                case "Air Conditioner" -> "\\b(ac|air con|air conditioner)\\b";
                case "Washing Machine" -> "\\b(washing machine|washer|laundry)\\b";
                case "Cooking Appliance" -> "\\b(rice cooker|stove|cooker|oven)\\b";
                case "Refrigerator" -> "\\b(fridge|refrigerator|freezer)\\b";
                default -> "(?!)";
            };
            if(Pattern.compile(pattern).matcher(lower).find()) { alias=a; aliases++; }
        }
        return aliases==1?alias:null;
    }
    private static final String[] DAYS={"mon","tue","wed","thu","fri","sat","sun"};
    /** Parses explicit weekdays and ranges without guessing unspecified usage days. */
    private boolean[] weekdays(String text) {
        boolean[] days=new boolean[7]; String lower=text.toLowerCase(Locale.ROOT);
        if(lower.contains("every day") || lower.contains("everyday") || lower.contains("daily")) { for(int i=0;i<7;i++) days[i]=true; return days; }
        if(lower.contains("weekdays")) for(int i=0;i<5;i++) days[i]=true;
        if(lower.contains("weekends")) { days[5]=true; days[6]=true; }
        String names="(mon(?:day)?|tue(?:sday)?|wed(?:nesday)?|thu(?:rsday)?|fri(?:day)?|sat(?:urday)?|sun(?:day)?)";
        Matcher range=Pattern.compile("\\b"+names+"\\s*(?:to|through|-)\\s*"+names+"\\b").matcher(lower);
        while(range.find()) {
            int start=dayIndex(range.group(1)), end=dayIndex(range.group(2));
            for(int d=start;;d=(d+1)%7) { days[d]=true; if(d==end) break; }
        }
        String[] full={"monday","tuesday","wednesday","thursday","friday","saturday","sunday"};
        for(int i=0;i<7;i++) if(Pattern.compile("\\b(?:"+DAYS[i]+"|"+full[i]+")\\b").matcher(lower).find()) days[i]=true;
        for(boolean value:days) if(value) return days;
        return null;
    }
    /** Converts a recognized weekday name into its Monday-first index. */
    private int dayIndex(String name) { for(int i=0;i<7;i++) if(name.startsWith(DAYS[i])) return i; return -1; }
    /** Explicit phrases are parsed without paid AI. Unclear language opens the editable check-in instead of guessing. */
    public JsonHelper parse(String text) throws InvalidInputException {
        String lower=text.toLowerCase(Locale.ROOT);
        boolean scheduleIntent=lower.matches("(?s).*\\b(week|weekly|schedule|vacation|holiday|away|unchanged|weekdays|weekends|monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b.*")
            || Pattern.compile("\\d{4}-\\d{2}-\\d{2}").matcher(lower).find();
        if(!scheduleIntent) return null;
        if(lower.contains("?") || lower.startsWith("how ") || lower.startsWith("why ")) return null;
        JsonHelper changes=JsonHelper.array(), dates=JsonHelper.array();
        String[] parts=text.split("[;\\n]+");
        for(String part:parts) {
            Appliance a=match(part);
            Matcher duration=Pattern.compile("(\\d+(?:\\.\\d+)?)\\s*(hours?|hrs?|h|minutes?|mins?|m)\\b",Pattern.CASE_INSENSITIVE).matcher(part);
            if(a==null || !duration.find()) return review();
            if(Pattern.compile("(?i)\\b(except|not|never|twice|instead)\\b|(?<![0-9])[-−]\\s*\\d+(?:\\.\\d+)?\\s*(?:hours?|hrs?|h|minutes?|mins?|m)\\b").matcher(part).find()) return review();
            String amount=duration.group(1), unit=duration.group(2);
            if(duration.find()) return review();
            double hours=Double.parseDouble(amount)*(unit.toLowerCase(Locale.ROOT).startsWith("h")?1:1.0/60);
            if(hours>24 || a.isAlwaysOn() && hours!=24) throw new InvalidInputException(a.isAlwaysOn()?a.getName()+" must remain on 24/7.":"Hours must be between 0 and 24.");
            Matcher date=Pattern.compile("\\d{4}-\\d{2}-\\d{2}").matcher(part);
            if(date.find()) {
                String from=date.group(), to=date.find()?date.group():from;
                dates.add(JsonHelper.object().put("applianceId",a.getId()).put("name",a.getName()).put("from",from).put("to",to).put("hours",hours));
            } else {
                boolean[] days=weekdays(part); if(days==null) return review();
                // A phrase describing a weekly routine replaces its active days; "0 hours on..." changes only those days.
                double[] week=hours==0?a.getWeeklyHours():new double[7];
                for(int i=0;i<7;i++) if(days[i]) week[i]=hours;
                JsonHelper w=JsonHelper.array(); for(double h:week) w.add(h);
                changes.add(device(a).put("weeklyHours",w));
            }
        }
        if(changes.size()==0 && dates.size()==0) return review();
        return JsonHelper.object().put("status","schedule_review").put("reply","Review these proposed hours before saving. Recurring changes start today; date exceptions apply only to the selected dates. Nothing has been saved yet.")
            .put("scheduleChanges",changes).put("dateChanges",dates);
    }
}

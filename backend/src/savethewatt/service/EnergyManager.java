package savethewatt.service;

import java.io.IOException;
import java.time.LocalDate;
import java.time.Clock;
import java.time.ZoneId;
import savethewatt.exception.*;
import savethewatt.model.*;
import savethewatt.storage.FileManager;

/** The application's central in-memory state, backed by plain arrays and text files. */
public class EnergyManager {
    public static final int MAX_APPLIANCES = 100, MAX_ROOMS = 20, MAX_READINGS = 365;
    private final Appliance[] appliances = new Appliance[MAX_APPLIANCES];
    private final Room[] rooms = new Room[MAX_ROOMS];
    private final MeterReading[] readings = new MeterReading[MAX_READINGS];
    private int applianceCount, roomCount, readingCount;
    private final FileManager files;
    private final UsageLog[] logs = new UsageLog[10000];
    private int logCount;
    private UserSettings settings;
    private final UsagePlan[] plans = new UsagePlan[10000];
    private final UsageOverride[] overrides = new UsageOverride[10000];
    private int planCount, overrideCount;
    private LocalDate lastReviewed;
    private final Clock clock;
    /** Returns the current Malaysian date from the configured application clock. */
    public LocalDate today() { return LocalDate.now(clock); }


    /** Initializes the EnergyManager object from its supplied values. */
    public EnergyManager(FileManager files) throws IOException, InvalidInputException {
        this(files, Clock.system(ZoneId.of("Asia/Kuala_Lumpur")));
    }
    /** Initializes the EnergyManager object from its supplied values. */
    public EnergyManager(FileManager files, Clock clock) throws IOException, InvalidInputException {
        this.files = files;
        this.clock = clock;
        roomCount = files.loadRooms(rooms);
        applianceCount = files.loadAppliances(appliances);
        readingCount = files.loadReadings(readings);
        settings = files.loadSettings();
        logCount = files.loadUsage(logs);
        planCount = files.loadPlans(plans);
        overrideCount = files.loadOverrides(overrides);
        lastReviewed = files.loadReview();
        if (planCount == 0 && applianceCount > 0) {
            // Legacy inventories had no creation date. The earliest log is the first known tracking date.
            for (int i=0;i<applianceCount;i++) {
                Appliance a=appliances[i]; LocalDate start=today();
                for(int j=0;j<logCount;j++) if(logs[j].applianceId().equals(a.getId()) && logs[j].date().isBefore(start)) start=logs[j].date();
                a.configureSchedule(a.isAlwaysOn(),a.getWeeklyHours(),start);
                plans[planCount++]=UsagePlan.snapshot(a,start,true);
            }
            // Ask for a first review after upgrading, without rewriting any existing logs.
            saveInventory(appliances,applianceCount,plans,planCount,overrides,overrideCount,lastReviewed);
        }
        // Refuse inconsistent stored data instead of silently deleting it.
        for (int i = 0; i < applianceCount; i++) findRoom(appliances[i].getRoomId());
    }

    /** Persists every assistant reply before either interface displays it. */
    public synchronized void logAiReply(savethewatt.server.JsonHelper reply) throws IOException {
        files.appendAiReply(reply);
    }

    /** Reloads the latest persisted AI replies without creating an unbounded collection. */
    public synchronized savethewatt.server.JsonHelper getAiHistory() throws IOException {
        return files.loadAiHistory();
    }

    /** Archives generated reports using the same household data directory as other TXT files. */
    public synchronized String saveReport(String content) throws IOException {
        return files.saveReport(content);
    }

    /** Returns the stored rooms value. */
    public synchronized Room[] getRooms() {
        Room[] copy = new Room[roomCount];
        System.arraycopy(rooms, 0, copy, 0, roomCount);
        return copy;
    }
    /** Returns the stored appliances value. */
    public synchronized Appliance[] getAppliances() {
        Appliance[] copy = new Appliance[applianceCount];
        System.arraycopy(appliances, 0, copy, 0, applianceCount);
        return copy;
    }
    /** Returns the stored readings value. */
    public synchronized MeterReading[] getReadings() {
        MeterReading[] copy = new MeterReading[readingCount];
        System.arraycopy(readings, 0, copy, 0, readingCount);
        return copy;
    }
    /** Returns the stored settings value. */
    public synchronized UserSettings getSettings() { return settings; }
    /** Persists replacement preferences before changing the in-memory settings reference. */
    public synchronized void updateSettings(UserSettings newSettings) throws IOException {
        files.saveSettings(newSettings);
        settings = newSettings;
    }

    /** Finds an unused room ID by looping over stored room objects. */
    private String nextRoomId() {
        for (int n = 1; ; n++) {
            String candidate = String.format("R%03d", n);
            boolean found = false;
            for (int i = 0; i < roomCount; i++) if (rooms[i].getId().equals(candidate)) found = true;
            if (!found) return candidate;
        }
    }
    /** Returns the stored usage logs value. */
    public synchronized UsageLog[] getUsageLogs() {
        UsageLog[] result = new UsageLog[logCount];
        System.arraycopy(logs, 0, result, 0, logCount);
        return result;
    }
    /** Checks capacity and atomically saves a confirmed usage batch before updating memory. */
    public synchronized void appendUsage(UsageLog[] batch) throws IOException, InvalidInputException {
        if (logCount + batch.length > logs.length) throw new StorageFullException("Usage log capacity reached.");
        UsageLog[] updated = new UsageLog[logs.length];
        System.arraycopy(logs, 0, updated, 0, logCount);
        System.arraycopy(batch, 0, updated, logCount, batch.length);
        files.saveUsage(updated, logCount + batch.length);
        System.arraycopy(batch, 0, logs, logCount, batch.length);
        logCount += batch.length;
    }
    /** Finds an unused device ID, including historical plans so deleted IDs are not reused. */
    public synchronized String newApplianceId(int offset) {
        int available=0;
        for (int n = 1; ; n++) {
            String candidate = String.format("A%03d", n);
            boolean found = false;
            for (int i = 0; i < applianceCount; i++) if (appliances[i].getId().equals(candidate)) found = true;
            for (int i = 0; i < logCount; i++) if (logs[i].applianceId().equals(candidate)) found = true;
            for (int i = 0; i < planCount; i++) if (plans[i].getApplianceId().equals(candidate)) found = true;
            if (!found && available++ == offset) return candidate;
        }
    }
    /** Searches the active room array or throws the custom not-found exception. */
    public synchronized Room findRoom(String id) throws NotFoundException {
        for (int i = 0; i < roomCount; i++) if (rooms[i].getId().equals(id)) return rooms[i];
        throw new NotFoundException("Room not found: " + id);
    }
    /** Searches the active appliance array or throws the custom not-found exception. */
    public synchronized Appliance findAppliance(String id) throws NotFoundException {
        for (int i = 0; i < applianceCount; i++) if (appliances[i].getId().equals(id)) return appliances[i];
        throw new NotFoundException("Appliance not found: " + id);
    }

    /** Validates uniqueness and capacity before adding and saving a room. */
    public synchronized Room addRoom(String name) throws InvalidInputException, IOException {
        if (roomCount == rooms.length) throw new StorageFullException("Room storage is full.");
        Room room = new Room(nextRoomId(), name);
        for (int i = 0; i < roomCount; i++)
            if (rooms[i].getName().equalsIgnoreCase(room.getName()))
                throw new InvalidInputException("A room with that name already exists.");
        rooms[roomCount] = room;
        try { files.saveRooms(rooms, roomCount + 1); }
        catch (IOException e) { rooms[roomCount] = null; throw e; }
        roomCount++;
        return room;
    }
    /** Validates a new room name and rolls memory back if TXT persistence fails. */
    public synchronized Room renameRoom(String id, String name) throws InvalidInputException, IOException {
        Room old = findRoom(id);
        Room replacement = new Room(id, name);
        for (int i = 0; i < roomCount; i++) {
            if (!rooms[i].getId().equals(id) && rooms[i].getName().equalsIgnoreCase(replacement.getName()))
                throw new InvalidInputException("A room with that name already exists.");
        }
        for (int i = 0; i < roomCount; i++) {
            if (rooms[i].getId().equals(id)) {
                rooms[i] = replacement;
                try { files.saveRooms(rooms, roomCount); }
                catch (IOException e) { rooms[i] = old; throw e; }
                return replacement;
            }
        }
        throw new NotFoundException("Room not found.");
    }
    /** Rejects linked rooms, then deletes an empty room using a new array and counter. */
    public synchronized void deleteRoom(String id) throws InvalidInputException, IOException {
        findRoom(id);
        for (int i = 0; i < applianceCount; i++)
            if (appliances[i].getRoomId().equals(id))
                throw new InvalidInputException("Move or remove the room's appliances before deleting it.");
        Room[] updated = new Room[rooms.length];
        int count = 0;
        for (int i = 0; i < roomCount; i++)
            if (!rooms[i].getId().equals(id)) updated[count++] = rooms[i];
        files.saveRooms(updated, count);
        System.arraycopy(updated, 0, rooms, 0, rooms.length);
        roomCount = count;
    }

    /** Creates a validated regular or cooling subclass for the requested power model. */
    private Appliance createAppliance(String id, String type, String name, String roomId,
                                      double wattage, double hours, int quantity, double dutyCycle)
            throws InvalidInputException {
        findRoom(roomId);
        if ("REGULAR".equalsIgnoreCase(type))
            return new RegularAppliance(id, name, roomId, wattage, hours, quantity);
        if ("COOLING".equalsIgnoreCase(type))
            return new CoolingAppliance(id, name, roomId, wattage, hours, quantity, dutyCycle);
        throw new InvalidInputException("Appliance type must be REGULAR or COOLING.");
    }
    /** Creates and persists a registered appliance with its initial weekly plan. */
    public synchronized Appliance addAppliance(String type, String name, String roomId,
            double wattage, double hours, int quantity, double dutyCycle) throws InvalidInputException, IOException {
        return addAppliance(type,name,roomId,wattage,hours,quantity,dutyCycle,
            "COOLING".equalsIgnoreCase(type)?"Air Conditioner":"Custom");
    }
    /** Creates and persists a registered appliance with its initial weekly plan. */
    public synchronized Appliance addAppliance(String type,String name,String roomId,double watts,
            double hours,int qty,double duty,String category) throws InvalidInputException, IOException {
        Appliance a=createAppliance(newApplianceId(0),type,name,roomId,watts,hours,qty,duty);
        a.setCategory(category); a.configureSchedule(a.isAlwaysOn(),a.getWeeklyHours(),today());
        commitDevices(new Appliance[]{a},new UsageOverride[0],false);
        return a;
    }
    /** Replaces a validated appliance while preserving its tracking history. */
    public synchronized Appliance updateAppliance(String id,String type,String name,String roomId,
            double watts,double hours,int qty,double duty) throws InvalidInputException, IOException {
        return updateAppliance(id,type,name,roomId,watts,hours,qty,duty,findAppliance(id).getCategory());
    }
    /** Replaces a validated appliance while preserving its tracking history. */
    public synchronized Appliance updateAppliance(String id,String type,String name,String roomId,
            double watts,double hours,int qty,double duty,String category) throws InvalidInputException, IOException {
        Appliance old=findAppliance(id);
        Appliance a=createAppliance(id,type,name,roomId,watts,hours,qty,duty); a.setCategory(category);
        double[] week=old.getWeeklyHours();
        // Legacy endpoint changes the runtime on the existing active days.
        for(int i=0;i<7;i++) if(week[i]>0) week[i]=hours;
        a.configureSchedule(old.isAlwaysOn(),week,old.getCreatedOn());
        commitDevices(new Appliance[]{a},new UsageOverride[0],false); return a;
    }
    /** Delegates a complete inventory transaction to the atomic TXT writer. */
    private void saveInventory(Appliance[] a,int ac,UsagePlan[] p,int pc,UsageOverride[] o,int oc,LocalDate review) throws IOException {
        files.saveInventory(a,ac,p,pc,o,oc,review);
    }
    /** Validate the whole change, then atomically persist a new inventory before changing in-memory state. */
    public synchronized void commitDevices(Appliance[] changes,UsageOverride[] exceptions,boolean reviewed)
            throws InvalidInputException, IOException {
        Appliance[] next=appliances.clone(); int count=applianceCount;
        UsagePlan[] nextPlans=plans.clone(); int pc=planCount;
        UsageOverride[] nextOverrides=overrides.clone(); int oc=overrideCount;
        for(int i=0;i<changes.length;i++) {
            Appliance a=changes[i]; findRoom(a.getRoomId());
            for(int j=0;j<i;j++) if(changes[j].getId().equals(a.getId())) throw new InvalidInputException("Duplicate device change.");
            int index=-1;
            for(int j=0;j<count;j++) if(next[j].getId().equals(a.getId())) index=j;
            if(index<0) { if(count==next.length) throw new StorageFullException("Appliance storage is full."); index=count++; }
            next[index]=a;
            UsagePlan plan=UsagePlan.snapshot(a,today(),true);
            int pi=-1;
            for(int j=0;j<pc;j++) if(nextPlans[j].getApplianceId().equals(a.getId()) && nextPlans[j].getEffectiveFrom().equals(today())) pi=j;
            if(pi<0) { if(pc==nextPlans.length) throw new StorageFullException("Usage plan history is full."); pi=pc++; }
            nextPlans[pi]=plan;
        }
        for(UsageOverride o:exceptions) {
            Appliance a=null;
            for(int j=0;j<count;j++) if(next[j].getId().equals(o.applianceId())) a=next[j];
            if(a==null) throw new NotFoundException("Device not found.");
            if(o.date().isBefore(a.getCreatedOn())) throw new InvalidInputException("An exception cannot precede the device's tracking date.");
            if(a.isAlwaysOn() && o.hours()!=24) throw new InvalidInputException(a.getName()+" must remain on 24/7.");
            int oi=-1;
            for(int j=0;j<oc;j++) if(nextOverrides[j].applianceId().equals(o.applianceId()) && nextOverrides[j].date().equals(o.date())) oi=j;
            if(oi<0) { if(oc==nextOverrides.length) throw new StorageFullException("Date exception storage is full."); oi=oc++; }
            nextOverrides[oi]=o;
        }
        LocalDate review=reviewed || (lastReviewed==null && applianceCount==0 && count>0)?today():lastReviewed;
        saveInventory(next,count,nextPlans,pc,nextOverrides,oc,review);
        System.arraycopy(next,0,appliances,0,appliances.length); applianceCount=count;
        System.arraycopy(nextPlans,0,plans,0,plans.length); planCount=pc;
        System.arraycopy(nextOverrides,0,overrides,0,overrides.length); overrideCount=oc;
        lastReviewed=review;
    }
    /** Removes a device from active use while keeping its earlier dated estimates. */
    public synchronized void deleteAppliance(String id) throws InvalidInputException, IOException {
        Appliance a=findAppliance(id); Appliance[] next=new Appliance[appliances.length]; int count=0;
        for(int i=0;i<applianceCount;i++) if(!appliances[i].getId().equals(id)) next[count++]=appliances[i];
        UsagePlan[] nextPlans=plans.clone(); int pc=planCount, index=-1;
        for(int i=0;i<pc;i++) if(nextPlans[i].getApplianceId().equals(id) && nextPlans[i].getEffectiveFrom().equals(today())) index=i;
        if(index<0) { if(pc==nextPlans.length) throw new StorageFullException("Usage plan history is full."); index=pc++; }
        nextPlans[index]=UsagePlan.snapshot(a,today(),false);
        saveInventory(next,count,nextPlans,pc,overrides,overrideCount,lastReviewed);
        System.arraycopy(next,0,appliances,0,appliances.length); applianceCount=count;
        System.arraycopy(nextPlans,0,plans,0,plans.length); planCount=pc;
    }
    /** Returns the stored last reviewed value. */
    public synchronized LocalDate getLastReviewed() { return lastReviewed; }
    /** Returns the stored overrides value. */
    public synchronized UsageOverride[] getOverrides() {
        UsageOverride[] copy=new UsageOverride[overrideCount]; System.arraycopy(overrides,0,copy,0,overrideCount); return copy;
    }
    /** Finds the latest plan snapshot effective on or before the requested date. */
    public synchronized UsagePlan planFor(String id,LocalDate date) {
        UsagePlan latest=null;
        for(int i=0;i<planCount;i++) if(plans[i].getApplianceId().equals(id) && !plans[i].getEffectiveFrom().isAfter(date)
            && (latest==null || !plans[i].getEffectiveFrom().isBefore(latest.getEffectiveFrom()))) latest=plans[i];
        return latest;
    }
    /** Applies protected full-day power, then date exceptions, then the weekday routine. */
    public synchronized double plannedHours(String id,LocalDate date) {
        UsagePlan p=planFor(id,date);
        if(p==null || !p.isActive()) return 0;
        if(p.isAlwaysOn()) return 24;
        for(int i=overrideCount-1;i>=0;i--) if(overrides[i].applianceId().equals(id) && overrides[i].date().equals(date)) return overrides[i].hours();
        return p.hoursOn(date);
    }
    /** Calculates estimated energy from the effective power snapshot and scheduled hours. */
    public synchronized double plannedEnergy(String id,LocalDate date) {
        UsagePlan p=planFor(id,date); return p==null?0:p.energy(plannedHours(id,date));
    }
    /** Sums the next requested number of calendar dates, including weekly days off. */
    public synchronized double forecastEnergy(String id,int days) {
        double total=0; for(int i=0;i<days;i++) total+=plannedEnergy(id,today().plusDays(i)); return total;
    }
    /** Builds a deduplicated plain array of IDs from plan and usage history. */
    public synchronized String[] trackedIds() {
        String[] ids=new String[planCount+logCount]; int count=0;
        for(int i=0;i<planCount+logCount;i++) {
            String id=i<planCount?plans[i].getApplianceId():logs[i-planCount].applianceId(); boolean found=false;
            for(int j=0;j<count;j++) if(ids[j].equals(id)) { found=true; break; }
            if(!found) ids[count++]=id;
        }
        String[] result=new String[count]; System.arraycopy(ids,0,result,0,count); return result;
    }
    /** Logged totals replace that device's scheduled estimate for that day; never double count. */
    public synchronized double dailyEnergy(LocalDate date,String[] ids) {
        double total=0;
        for(String id:ids) {
            double logged=0; boolean found=false, explicit=false;
            for(int j=0;j<overrideCount;j++) if(overrides[j].applianceId().equals(id) && overrides[j].date().equals(date)) explicit=true;
            for(int j=0;j<logCount;j++) if(logs[j].applianceId().equals(id) && logs[j].date().equals(date)) { logged+=logs[j].kwh(); found=true; }
            UsagePlan p=planFor(id,date);
            total+=(explicit || p!=null && p.isAlwaysOn())?plannedEnergy(id,date):(found?logged:plannedEnergy(id,date));
        }
        return total;
    }
    /** Validates increasing reading dates and non-decreasing cumulative kWh before saving. */
    public synchronized MeterReading addReading(LocalDate date, double kwh)
            throws InvalidInputException, IOException {
        if (readingCount == readings.length) throw new StorageFullException("Meter reading storage is full.");
        MeterReading newReading = new MeterReading(String.format("M%03d", readingCount + 1), date, kwh);
        if (readingCount > 0) {
            MeterReading previous = readings[readingCount - 1];
            if (!date.isAfter(previous.getDate()))
                throw new InvalidMeterReadingException("Reading date must be later than the most recent reading.");
            if (kwh < previous.getReadingKwh())
                throw new InvalidMeterReadingException("Cumulative reading cannot be lower than the previous reading.");
        }
        readings[readingCount] = newReading;
        try { files.saveReadings(readings, readingCount + 1); }
        catch (IOException e) { readings[readingCount] = null; throw e; }
        readingCount++;
        return newReading;
    }
    /** Allows removal only of the latest cumulative meter reading. */
    public synchronized void deleteLatestReading(String id) throws InvalidInputException, IOException {
        if (readingCount == 0 || !readings[readingCount-1].getId().equals(id))
            throw new InvalidMeterReadingException("Only the latest meter reading can be deleted.");
        files.saveReadings(readings, readingCount - 1);
        readings[--readingCount] = null;
    }
}

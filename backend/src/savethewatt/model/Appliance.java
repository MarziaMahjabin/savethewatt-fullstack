package savethewatt.model;

import savethewatt.exception.InvalidInputException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;

/** Parent class for different appliance energy calculation methods. */
public abstract class Appliance {
    private final String id, name, roomId;
    private String category = "Custom";
    private final double wattage, hoursPerDay;
    private final int quantity;
    private boolean alwaysOn;
    private double[] weeklyHours = new double[7];
    private LocalDate createdOn = LocalDate.now(ZoneId.of("Asia/Kuala_Lumpur"));

    /** Initializes the Appliance object from its supplied values. */
    protected Appliance(String id, String name, String roomId, double wattage,
                        double hoursPerDay, int quantity) throws InvalidInputException {
        if (id == null || id.isBlank() || roomId == null || roomId.isBlank())
            throw new InvalidInputException("Appliance and room IDs are required.");
        if (name == null || name.isBlank() || name.length() > 100 || name.contains("|")
                || name.contains("\n") || name.contains("\r"))
            throw new InvalidInputException("Appliance name must contain 1–100 characters without a pipe or newline.");
        if (!Double.isFinite(wattage) || wattage <= 0 || wattage > 100000)
            throw new InvalidInputException("Wattage must be greater than 0 and at most 100000 W.");
        if (!Double.isFinite(hoursPerDay) || hoursPerDay < 0 || hoursPerDay > 24)
            throw new InvalidInputException("Daily usage must be between 0 and 24 hours.");
        if (quantity < 1 || quantity > 100)
            throw new InvalidInputException("Quantity must be between 1 and 100.");
        this.id = id; this.name = name.trim(); this.roomId = roomId;
        this.wattage = wattage; this.hoursPerDay = hoursPerDay; this.quantity = quantity;
        for (int i = 0; i < 7; i++) weeklyHours[i] = hoursPerDay;
    }

    /** Returns the stored category value. */
    public String getCategory() { return category; }
    /** Validates the category before storing it in a TXT-safe appliance object. */
    public void setCategory(String value) throws InvalidInputException {
        if (value == null || value.isBlank() || value.length() > 60 || value.matches("(?s).*[|\\r\\n].*"))
            throw new InvalidInputException("Invalid appliance category.");
        category = value;
    }
    /** Returns the stored id value. */
    public String getId() { return id; }
    /** Returns the stored name value. */
    public String getName() { return name; }
    /** Returns the stored room id value. */
    public String getRoomId() { return roomId; }
    /** Returns the stored wattage value. */
    public double getWattage() { return wattage; }
    /** Fridges/freezers are protected even when imported under Custom. Other essentials may be marked explicitly. */
    public static boolean requiresContinuousPower(String name, String category) {
        String n = name.toLowerCase(Locale.ROOT);
        return "Refrigerator".equals(category) || n.matches(".*\\b(fridge|refrigerator|freezer)\\b.*");
    }
    /** Returns the stored always on value. */
    public boolean isAlwaysOn() { return alwaysOn || requiresContinuousPower(name, category); }
    /** Returns the stored hours per day value. */
    public double getHoursPerDay() {
        if(isAlwaysOn()) return 24;
        double max=0; for(double h:weeklyHours) max=Math.max(max,h); return max;
    }
    /** Returns the stored created on value. */
    public LocalDate getCreatedOn() { return createdOn; }
    /** Returns the stored weekly hours value. */
    public double[] getWeeklyHours() {
        double[] copy = weeklyHours.clone();
        if (isAlwaysOn()) for (int i = 0; i < 7; i++) copy[i] = 24;
        return copy;
    }
    /** Returns the stored average hours value. */
    public double getAverageHours() {
        double sum = 0;
        for (double h : getWeeklyHours()) sum += h;
        return sum / 7;
    }
    /** Validates seven daily hours and records whether the device must stay powered on. */
    public void configureSchedule(boolean continuous, double[] hours, LocalDate created) throws InvalidInputException {
        if (hours == null || hours.length != 7 || created == null)
            throw new InvalidInputException("Provide seven daily hours, Monday to Sunday, and a start date.");
        for (double h : hours) if (!Double.isFinite(h) || h < 0 || h > 24)
            throw new InvalidInputException("Every day's usage must be between 0 and 24 hours.");
        alwaysOn = continuous;
        weeklyHours = hours.clone();
        createdOn = created;
    }
    /** Returns the stored quantity value. */
    public int getQuantity() { return quantity; }
    /** Returns the stored duty cycle value. */
    public double getDutyCycle() { return 1.0; }
    /** Returns the stored type value. */
    public abstract String getType();
    /** Overrides daily energy calculation using the subtype power model and average weekly hours. */
    public abstract double calculateEnergy(); // kWh per day
    /** Scales the average daily estimate by a specified number of days. */
    public double calculateMonthlyEnergy(int days) { return calculateEnergy() * days; }
}

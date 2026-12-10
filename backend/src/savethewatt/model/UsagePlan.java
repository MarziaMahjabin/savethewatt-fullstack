package savethewatt.model;

import java.time.LocalDate;
import savethewatt.exception.InvalidInputException;

/** A dated snapshot: subsequent edits/deletion must not rewrite earlier chart estimates. */
public final class UsagePlan {
    private final String applianceId;
    private final LocalDate effectiveFrom;
    private final double watts, dutyCycle;
    private final int quantity;
    private final boolean alwaysOn, active;
    private final double[] weeklyHours;

    /** Initializes the UsagePlan object from its supplied values. */
    public UsagePlan(String id, LocalDate from, double watts, int quantity, double duty,
                     boolean alwaysOn, boolean active, double[] hours) throws InvalidInputException {
        if (id == null || id.isBlank() || from == null || hours == null || hours.length != 7
            || !Double.isFinite(watts) || watts <= 0 || watts > 100000 || quantity < 1 || quantity > 100
            || !Double.isFinite(duty) || duty <= 0 || duty > 1)
            throw new InvalidInputException("Invalid usage plan.");
        for (double h : hours) if (!Double.isFinite(h) || h < 0 || h > 24)
            throw new InvalidInputException("Plan hours must be between 0 and 24.");
        this.applianceId=id; this.effectiveFrom=from; this.watts=watts; this.quantity=quantity;
        this.dutyCycle=duty; this.alwaysOn=alwaysOn; this.active=active; this.weeklyHours=hours.clone();
    }
    /** Copies the device power factors and routine into a dated historical plan. */
    public static UsagePlan snapshot(Appliance a, LocalDate date, boolean active) throws InvalidInputException {
        return new UsagePlan(a.getId(),date,a.getWattage(),a.getQuantity(),a.getDutyCycle(),
            a.isAlwaysOn(),active,a.getWeeklyHours());
    }
    /** Returns the stored appliance id value. */
    public String getApplianceId() { return applianceId; }
    /** Returns the stored effective from value. */
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    /** Returns the stored watts value. */
    public double getWatts() { return watts; }
    /** Returns the stored quantity value. */
    public int getQuantity() { return quantity; }
    /** Returns the stored duty cycle value. */
    public double getDutyCycle() { return dutyCycle; }
    /** Returns the stored always on value. */
    public boolean isAlwaysOn() { return alwaysOn; }
    /** Returns the stored active value. */
    public boolean isActive() { return active; }
    /** Returns the stored weekly hours value. */
    public double[] getWeeklyHours() { return weeklyHours.clone(); }
    /** Returns the scheduled powered hours for the requested weekday, respecting deletion and 24/7 protection. */
    public double hoursOn(LocalDate date) { return active ? (alwaysOn ? 24 : weeklyHours[date.getDayOfWeek().getValue()-1]) : 0; }
    /** Converts powered hours into estimated kWh using this plan snapshot. */
    public double energy(double hours) { return active ? watts*quantity*dutyCycle*hours/1000 : 0; }
}

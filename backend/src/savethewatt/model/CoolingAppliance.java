package savethewatt.model;

import savethewatt.exception.InvalidInputException;

/** Duty cycle is a user estimate of how much of the entered time the compressor runs. */
public class CoolingAppliance extends Appliance {
    private final double dutyCycle;

    /** Initializes the CoolingAppliance object from its supplied values. */
    public CoolingAppliance(String id, String name, String roomId, double wattage,
                            double hoursPerDay, int quantity, double dutyCycle) throws InvalidInputException {
        super(id, name, roomId, wattage, hoursPerDay, quantity);
        if (!Double.isFinite(dutyCycle) || dutyCycle <= 0 || dutyCycle > 1)
            throw new InvalidInputException("Cooling duty cycle must be greater than 0 and at most 1.");
        this.dutyCycle = dutyCycle;
    }
    /** Returns the stored type value. */
    @Override public String getType() { return "COOLING"; }
    /** Returns the stored duty cycle value. */
    @Override public double getDutyCycle() { return dutyCycle; }
    /** Overrides daily energy calculation using the subtype power model and average weekly hours. */
    @Override public double calculateEnergy() {
        return getWattage() / 1000.0 * getAverageHours() * getQuantity() * dutyCycle;
    }
}

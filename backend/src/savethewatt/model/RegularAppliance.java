package savethewatt.model;

import savethewatt.exception.InvalidInputException;

/** Calculates average scheduled energy for devices that draw their stated input power while running. */
public class RegularAppliance extends Appliance {
    /** Initializes the RegularAppliance object from its supplied values. */
    public RegularAppliance(String id, String name, String roomId, double wattage,
                           double hoursPerDay, int quantity) throws InvalidInputException {
        super(id, name, roomId, wattage, hoursPerDay, quantity);
    }
    /** Returns the stored type value. */
    @Override public String getType() { return "REGULAR"; }
    /** Overrides daily energy calculation using the subtype power model and average weekly hours. */
    @Override public double calculateEnergy() {
        return getWattage() / 1000.0 * getAverageHours() * getQuantity();
    }
}

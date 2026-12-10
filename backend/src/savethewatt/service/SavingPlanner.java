package savethewatt.service;

import savethewatt.exception.InvalidInputException;
import savethewatt.model.Appliance;

/** Estimates hypothetical runtime savings while preserving continuous-power devices. */
public class SavingPlanner {
    /** Calculates hypothetical runtime savings while rejecting reductions to protected devices. */
    public double calculateSavedEnergy(Appliance appliance, double reducedHours, int days)
            throws InvalidInputException {
        if(appliance.isAlwaysOn() && reducedHours!=0) throw new InvalidInputException(appliance.getName()+" must remain on 24/7.");
        if (!Double.isFinite(reducedHours) || reducedHours < 0 || reducedHours > appliance.getHoursPerDay())
            throw new InvalidInputException("Hours reduced must be between zero and the appliance's daily usage.");
        return appliance.getWattage() / 1000.0 * reducedHours * appliance.getQuantity()
                * appliance.getDutyCycle() * days * (appliance.getHoursPerDay()==0?0:appliance.getAverageHours()/appliance.getHoursPerDay());
    }
}

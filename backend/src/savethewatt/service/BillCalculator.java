package savethewatt.service;

import savethewatt.model.Appliance;

/** Calculates household and room energy using polymorphic Appliance objects in plain arrays. */
public class BillCalculator {
    /** Sums polymorphic appliance calculations over the populated part of a plain array. */
    public double calculateDailyEnergy(Appliance[] appliances, int count) {
        double total = 0;
        for (int i = 0; i < count; i++) total += appliances[i].calculateEnergy();
        return total;
    }
    /** Applies the user-entered flat RM/kWh rate to the calculated energy. */
    public double calculateCost(double kwh, double rate) { return kwh * rate; }
    /** Sums the daily energy of appliances assigned to one room. */
    public double roomDailyEnergy(Appliance[] appliances, int count, String roomId) {
        double total = 0;
        for (int i = 0; i < count; i++)
            if (appliances[i].getRoomId().equals(roomId)) total += appliances[i].calculateEnergy();
        return total;
    }
    /** Finds the registered appliance with the largest average daily estimate. */
    public Appliance highestConsumer(Appliance[] appliances, int count) {
        if (count == 0) return null;
        Appliance highest = appliances[0];
        for (int i = 1; i < count; i++)
            if (appliances[i].calculateEnergy() > highest.calculateEnergy()) highest = appliances[i];
        return highest;
    }
}

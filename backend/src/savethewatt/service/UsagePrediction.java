package savethewatt.service;

import java.time.temporal.ChronoUnit;
import savethewatt.model.MeterReading;

/** Predicts energy from known daily usage or separate cumulative manual meter intervals. */
public class UsagePrediction {
    /** Scales a known daily estimate by the chosen forecast duration. */
    public double predictMonthlyEnergy(double estimatedDailyKwh, int days) {
        return estimatedDailyKwh * days;
    }
    /** Measured consumption from the first to the most recent recorded date. */
    public double measuredEnergy(MeterReading[] readings, int count) {
        return count < 2 ? 0 : readings[count - 1].getReadingKwh() - readings[0].getReadingKwh();
    }
    /** Calculates the date span covered by the stored cumulative readings. */
    public long measuredDays(MeterReading[] readings, int count) {
        return count < 2 ? 0 : ChronoUnit.DAYS.between(readings[0].getDate(), readings[count - 1].getDate());
    }
    /** Forecasts from measured meter intervals while keeping appliance estimates separate. */
    public Double predictFromMeter(MeterReading[] readings, int count, int days) {
        long elapsed = measuredDays(readings, count);
        return elapsed > 0 ? measuredEnergy(readings, count) / elapsed * days : null;
    }
}

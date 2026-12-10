package savethewatt.model;

import java.time.LocalDate;
import savethewatt.exception.InvalidMeterReadingException;

/** Represents one validated cumulative meter reading, identified by date and a stable ID. */
public class MeterReading {
    private final String id;
    private final LocalDate date;
    private final double readingKwh;
    /** Initializes the MeterReading object from its supplied values. */
    public MeterReading(String id, LocalDate date, double readingKwh) throws InvalidMeterReadingException {
        if (date == null || date.isAfter(LocalDate.now()) || !Double.isFinite(readingKwh)
                || readingKwh < 0 || readingKwh > 1e12)
            throw new InvalidMeterReadingException("Reading must be nonnegative and its date cannot be in the future.");
        this.id = id; this.date = date; this.readingKwh = readingKwh;
    }
    /** Returns the stored id value. */
    public String getId() { return id; }
    /** Returns the stored date value. */
    public LocalDate getDate() { return date; }
    /** Returns the stored reading kwh value. */
    public double getReadingKwh() { return readingKwh; }
}

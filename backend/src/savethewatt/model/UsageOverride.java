package savethewatt.model;

import java.time.LocalDate;
import savethewatt.exception.InvalidInputException;

/** Explicit date exception, including zero hours when the household is away. */
public record UsageOverride(String applianceId, LocalDate date, double hours) {
    /** Validates input and creates a model object before any persistent change. */
    public static UsageOverride checked(String id, LocalDate date, double hours) throws InvalidInputException {
        if (id == null || id.isBlank() || date == null || !Double.isFinite(hours) || hours < 0 || hours > 24)
            throw new InvalidInputException("Invalid date-specific usage.");
        return new UsageOverride(id,date,hours);
    }
}

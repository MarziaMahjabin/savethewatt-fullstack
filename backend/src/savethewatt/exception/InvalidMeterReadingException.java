package savethewatt.exception;

/** Reports dates or cumulative readings that violate the manual meter-reading rules. */
public class InvalidMeterReadingException extends InvalidInputException {
    /** Initializes the InvalidMeterReadingException object from its supplied values. */
    public InvalidMeterReadingException(String message) { super(message); }
}

package savethewatt.exception;

/** Reports a requested device or room ID that is absent from the household arrays. */
public class NotFoundException extends InvalidInputException {
    /** Initializes the NotFoundException object from its supplied values. */
    public NotFoundException(String message) { super(message); }
}

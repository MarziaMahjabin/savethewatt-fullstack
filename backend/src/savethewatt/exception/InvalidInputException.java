package savethewatt.exception;

/** Reports invalid household input so the console and HTTP boundary can handle it without crashing. */
public class InvalidInputException extends Exception {
    /** Initializes the InvalidInputException object from its supplied values. */
    public InvalidInputException(String message) { super(message); }
}

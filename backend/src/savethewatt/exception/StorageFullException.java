package savethewatt.exception;

/** Reports when a bounded plain array cannot store another application object. */
public class StorageFullException extends InvalidInputException {
    /** Initializes the StorageFullException object from its supplied values. */
    public StorageFullException(String message) { super(message); }
}

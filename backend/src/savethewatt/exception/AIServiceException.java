package savethewatt.exception;

/** Signals that the AI provider cannot answer; callers must offer a useful fallback. */
public class AIServiceException extends Exception {
    /** Creates a safe explanation that can be displayed without exposing credentials. */
    public AIServiceException(String message) {
        super(message);
    }

    /** Retains the underlying failure for debugging while keeping the public message safe. */
    public AIServiceException(String message, Throwable cause) {
        super(message, cause);
    }
}

package exceptions;

/**
 * Indicates a generic internal server error
 */
public class WebSocketException extends BasicResponseException {
    public WebSocketException(String message) {
        super(String.format("Error: %s", message), 500);
    }
}

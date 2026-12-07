package exceptions;

import com.google.gson.Gson;

import java.util.Map;

public class BasicResponseException extends Exception {

    private final int httpCode;

    public static final int BAD_REQUEST = 400;
    public static final int UNAUTHORIZED = 401;
    public static final int FORBIDDEN = 403;
    public static final int SERVER_ERROR = 500;

    public BasicResponseException(String message, int httpCode) {
        super(message);
        this.httpCode = httpCode;
    }

    public int getHttpCode() {
        return httpCode;
    }

    public String getJsonMessage() {
        return new Gson().toJson(Map.of("message", getMessage()));
    }

}

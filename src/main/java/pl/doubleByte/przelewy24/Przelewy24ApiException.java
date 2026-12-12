package pl.doubleByte.przelewy24;

public class Przelewy24ApiException extends RuntimeException {

    private final int statusCode;
    private final String errorMessage;

    private Przelewy24ApiException(String message, int statusCode, String errorMessage, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
        this.errorMessage = errorMessage;
    }

    static Przelewy24ApiException unexpectedStatus(String operation, int statusCode, String errorMessage) {
        return new Przelewy24ApiException(
                "Przelewy24 " + operation + " failed with HTTP " + statusCode + (errorMessage == null ? "" : ": " + errorMessage),
                statusCode, errorMessage, null);
    }

    static Przelewy24ApiException communicationFailure(String operation, Throwable cause) {
        return new Przelewy24ApiException("Error while communicating with Przelewy24 API during " + operation, -1, null, cause);
    }

    public int getStatusCode() {
        return statusCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }
}

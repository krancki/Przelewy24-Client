package pl.doubleByte.przelewy24;

public class Przelewy24ApiException extends RuntimeException {

    private final int statusCode;
    private final String errorMessage;

    protected Przelewy24ApiException(String message, int statusCode, String errorMessage, Throwable cause) {
        super(message, cause);
        this.statusCode = statusCode;
        this.errorMessage = errorMessage;
    }

    private static final String WRONG_CREDENTIALS_HINT = "Check posId and the API key (reportsKey) in Przelewy24Properties"
            + " and make sure they come from the same environment (sandbox or production) as the API URL.";
    private static final String SERVICE_NOT_ENABLED_HINT = "This Przelewy24 service is not enabled by default."
            + " If other calls with the same credentials succeed, ask Przelewy24 to enable it for your account.";

    static Przelewy24ApiException unexpectedStatus(String operation, int statusCode, String errorMessage) {
        return unexpectedStatus(operation, statusCode, errorMessage, Przelewy24ServiceAvailability.ENABLED_BY_DEFAULT);
    }

    static Przelewy24ApiException unexpectedStatus(String operation, int statusCode, String errorMessage, Przelewy24ServiceAvailability availability) {
        return new Przelewy24ApiException(
                "Przelewy24 " + operation + " failed with HTTP " + statusCode + (errorMessage == null ? "" : ": " + errorMessage)
                        + hintFor(statusCode, availability),
                statusCode, errorMessage, null);
    }

    private static String hintFor(int statusCode, Przelewy24ServiceAvailability availability) {
        if (statusCode != 401) {
            return "";
        }
        return switch (availability) {
            case ENABLED_BY_DEFAULT -> ". " + WRONG_CREDENTIALS_HINT;
            case ENABLED_ON_REQUEST -> ". " + SERVICE_NOT_ENABLED_HINT;
        };
    }

    static Przelewy24ApiException invalidResponse(String operation, int statusCode, Throwable cause) {
        return new Przelewy24ApiException(
                "Przelewy24 " + operation + " returned a response that could not be read (HTTP " + statusCode + ")",
                statusCode, null, cause);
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

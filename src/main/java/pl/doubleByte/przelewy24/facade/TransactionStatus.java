package pl.doubleByte.przelewy24.facade;

public enum TransactionStatus {
    NO_PAYMENT, ADVANCE_PAYMENT, PAYMENT_MADE, PAYMENT_RETURNED, UNKNOWN;

    public static TransactionStatus of(int code) {
        return switch (code) {
            case 0 -> NO_PAYMENT;
            case 1 -> ADVANCE_PAYMENT;
            case 2 -> PAYMENT_MADE;
            case 3 -> PAYMENT_RETURNED;
            default -> UNKNOWN;
        };
    }
}

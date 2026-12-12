package pl.doubleByte.przelewy24;

import java.math.BigDecimal;

public class Przelewy24InvalidAmountException extends IllegalArgumentException {

    private Przelewy24InvalidAmountException(String message) {
        super(message);
    }

    static Przelewy24InvalidAmountException missing() {
        return new Przelewy24InvalidAmountException("Amount is required");
    }

    static Przelewy24InvalidAmountException notPositive(BigDecimal amount) {
        return new Przelewy24InvalidAmountException("Amount must be greater than zero: " + amount.toPlainString());
    }

    static Przelewy24InvalidAmountException negative(BigDecimal amount) {
        return new Przelewy24InvalidAmountException("Amount must not be negative: " + amount.toPlainString());
    }

    static Przelewy24InvalidAmountException tooManyDecimalPlaces(BigDecimal amount) {
        return new Przelewy24InvalidAmountException("Amount must have at most 2 decimal places: " + amount.toPlainString());
    }

    static Przelewy24InvalidAmountException tooLarge(BigDecimal amount) {
        return new Przelewy24InvalidAmountException("Amount is too large: " + amount.toPlainString());
    }
}

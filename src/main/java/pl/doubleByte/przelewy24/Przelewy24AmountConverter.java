package pl.doubleByte.przelewy24;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class Przelewy24AmountConverter {

    private Przelewy24AmountConverter() {
    }

    static int toPositiveMinorUnits(BigDecimal amount) {
        int minorUnits = toMinorUnits(amount);
        if (minorUnits <= 0) {
            throw Przelewy24InvalidAmountException.notPositive(amount);
        }
        return minorUnits;
    }

    static int toNonNegativeMinorUnits(BigDecimal amount) {
        int minorUnits = toMinorUnits(amount);
        if (minorUnits < 0) {
            throw Przelewy24InvalidAmountException.negative(amount);
        }
        return minorUnits;
    }

    private static int toMinorUnits(BigDecimal amount) {
        if (amount == null) {
            throw Przelewy24InvalidAmountException.missing();
        }
        BigDecimal minorUnits;
        try {
            minorUnits = amount.movePointRight(2).setScale(0, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw Przelewy24InvalidAmountException.tooManyDecimalPlaces(amount);
        }
        try {
            return minorUnits.intValueExact();
        } catch (ArithmeticException e) {
            throw Przelewy24InvalidAmountException.tooLarge(amount);
        }
    }
}

package pl.doubleByte.przelewy24;

import java.math.BigDecimal;
import java.util.List;

final class Przelewy24ResponseValues {

    private Przelewy24ResponseValues() {
    }

    static BigDecimal toMajorUnits(Long minorUnits) {
        return minorUnits == null ? null : BigDecimal.valueOf(minorUnits, 2);
    }

    static long orZero(Long value) {
        return value == null ? 0L : value;
    }

    static int orZero(Integer value) {
        return value == null ? 0 : value;
    }

    static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }
}

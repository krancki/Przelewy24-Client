package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Przelewy24AmountConverterTest {

    @ParameterizedTest
    @CsvSource({"12.34,1234", "0.01,1", "10,1000", "10.000,1000", "21474836.47,2147483647"})
    void shouldConvertAmountToMinorUnits(String amount, int expected) {
        // when
        int minorUnits = Przelewy24AmountConverter.toPositiveMinorUnits(new BigDecimal(amount));

        // then
        assertThat(minorUnits).isEqualTo(expected);
    }

    @Test
    void shouldRejectAmountWithMoreThanTwoDecimalPlaces() {
        // when & then
        assertThatThrownBy(() -> Przelewy24AmountConverter.toPositiveMinorUnits(new BigDecimal("10.999")))
                .isInstanceOf(Przelewy24InvalidAmountException.class)
                .hasMessageContaining("2 decimal places");
    }

    @Test
    void shouldRejectAmountThatDoesNotFitIntoInteger() {
        // when & then
        assertThatThrownBy(() -> Przelewy24AmountConverter.toPositiveMinorUnits(new BigDecimal("21474836.48")))
                .isInstanceOf(Przelewy24InvalidAmountException.class)
                .hasMessageContaining("too large");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-0.01", "-100"})
    void shouldRejectNotPositiveAmount(String amount) {
        // when & then
        assertThatThrownBy(() -> Przelewy24AmountConverter.toPositiveMinorUnits(new BigDecimal(amount)))
                .isInstanceOf(Przelewy24InvalidAmountException.class);
    }

    @Test
    void shouldRejectMissingAmount() {
        // when & then
        assertThatThrownBy(() -> Przelewy24AmountConverter.toPositiveMinorUnits(null))
                .isInstanceOf(Przelewy24InvalidAmountException.class)
                .hasMessageContaining("required");
    }

    @Test
    void shouldAllowZeroWhenNonNegativeAmountIsExpected() {
        // when
        int minorUnits = Przelewy24AmountConverter.toNonNegativeMinorUnits(BigDecimal.ZERO);

        // then
        assertThat(minorUnits).isZero();
    }

    @Test
    void shouldRejectNegativeAmountWhenNonNegativeAmountIsExpected() {
        // when & then
        assertThatThrownBy(() -> Przelewy24AmountConverter.toNonNegativeMinorUnits(new BigDecimal("-1")))
                .isInstanceOf(Przelewy24InvalidAmountException.class)
                .hasMessageContaining("negative");
    }
}

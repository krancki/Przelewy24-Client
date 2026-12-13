package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.facade.BlikAlias;
import pl.doubleByte.przelewy24.facade.BlikCodeChargeData;
import pl.doubleByte.przelewy24.facade.CardPaymentData;
import pl.doubleByte.przelewy24.facade.SplitPaymentDetails;
import pl.doubleByte.przelewy24.facade.TransactionHistoryQuery;
import pl.doubleByte.przelewy24.facade.TransactionToken;
import pl.doubleByte.przelewy24.models.AdditionalDetails;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RequestObjectsValidationTest {

    @Test
    void shouldRejectBlankTransactionToken() {
        // when & then
        assertThatThrownBy(() -> TransactionToken.of(" ")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectBlikCodeWhichIsNotSixDigits() {
        // when & then
        assertThatThrownBy(() -> BlikCodeChargeData.builder().token(TransactionToken.of("token")).blikCode("12345").build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("6 digits");
    }

    @Test
    void shouldRejectBlikAliasLabelShorterThanFiveCharacters() {
        // when & then
        assertThatThrownBy(() -> BlikAlias.of("alias-1", "abc"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectInvalidCardNumber() {
        // when & then
        assertThatThrownBy(() -> SampleRequests.cardPayment("4111-1111", "737"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Card number");
    }

    @Test
    void shouldRejectInvalidCvv() {
        // when & then
        assertThatThrownBy(() -> CardPaymentData.builder()
                .transactionToken(TransactionToken.of("token"))
                .cardNumber("4111111111111111")
                .expiryDate(YearMonth.of(2030, 12))
                .cvv("12")
                .cardHolderName("Jan Kowalski")
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("CVV");
    }

    @Test
    void shouldRejectTransactionHistoryRangeLongerThan31Days() {
        // when & then
        assertThatThrownBy(() -> TransactionHistoryQuery.builder()
                .dateFrom(LocalDate.of(2026, 1, 1))
                .dateTo(LocalDate.of(2026, 2, 2))
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("31 days");
    }

    @Test
    void shouldRejectTransactionHistoryRangeWithDatesInWrongOrder() {
        // when & then
        assertThatThrownBy(() -> TransactionHistoryQuery.builder()
                .dateFrom(LocalDate.of(2026, 2, 1))
                .dateTo(LocalDate.of(2026, 1, 1))
                .build())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldAcceptTransactionHistoryRangeOf31Days() {
        // when
        TransactionHistoryQuery query = TransactionHistoryQuery.builder()
                .dateFrom(LocalDate.of(2026, 1, 1))
                .dateTo(LocalDate.of(2026, 2, 1))
                .build();

        // then
        assertThat(query.getType()).isEmpty();
    }

    @Test
    void shouldRequireAllSplitPaymentDetails() {
        // when & then
        assertThatThrownBy(() -> SplitPaymentDetails.builder()
                .vatAmount(new BigDecimal("23.00"))
                .invoiceNumber("FV/1/2026")
                .nip(" ")
                .iban("PL61109010140000071219812874")
                .build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("NIP");
    }

    @Test
    void shouldRejectTransferLabelLongerThan20Characters() {
        // when & then
        assertThatThrownBy(() -> SampleRequests.paymentDetails().withoutMethod().transferLabel("123456789012345678901").build())
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Transfer label");
    }

    @Test
    void shouldRequireShippingOrPsuInAdditionalDetails() {
        // when & then
        assertThatThrownBy(() -> new AdditionalDetails(null, null))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRequireCustomerIpAndUserAgentInPsu() {
        // when & then
        assertThatThrownBy(() -> new AdditionalDetails.PSU(" ", "Mozilla/5.0"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("IP");
    }
}

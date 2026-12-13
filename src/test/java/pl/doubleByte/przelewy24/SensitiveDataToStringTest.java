package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.facade.BlikAliasUpdateNotification;
import pl.doubleByte.przelewy24.facade.BlikCodeChargeData;
import pl.doubleByte.przelewy24.facade.CardInfo;
import pl.doubleByte.przelewy24.facade.CardPaymentData;
import pl.doubleByte.przelewy24.facade.CardPaymentNotification;
import pl.doubleByte.przelewy24.facade.OrderId;
import pl.doubleByte.przelewy24.facade.TransactionDetails;
import pl.doubleByte.przelewy24.facade.TransactionStatus;
import pl.doubleByte.przelewy24.facade.TransactionToken;
import pl.doubleByte.przelewy24.models.Card;
import pl.doubleByte.przelewy24.models.SchemeToken;

import java.math.BigDecimal;
import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;

class SensitiveDataToStringTest {

    private static final String CARD_NUMBER = "4111111111111111";
    private static final String CVV = "737";

    @Test
    void shouldNotExposeSecretsInPropertiesToString() {
        // when
        String text = SamplePrzelewy24Properties.sample().toString();

        // then
        assertThat(text)
                .doesNotContain(SamplePrzelewy24Properties.CRC)
                .doesNotContain(SamplePrzelewy24Properties.REPORTS_KEY);
    }

    @Test
    void shouldNotExposeCardNumberAndCvvInCardToString() {
        // given
        Card card = Card.builder().pan(CARD_NUMBER).expYear(2030).expMonth(12).clientName("Jan Kowalski").securityCode(CVV).build();

        // when
        String text = card.toString();

        // then
        assertThat(text).doesNotContain(CARD_NUMBER).doesNotContain(CVV);
    }

    @Test
    void shouldNotExposeCardNumberAndCvvInSchemeTokenToString() {
        // given
        SchemeToken token = SchemeToken.builder().pan(CARD_NUMBER).expYear(2030).expMonth(12).type("VISA").securityCode(CVV).build();

        // when
        String text = token.toString();

        // then
        assertThat(text).doesNotContain(CARD_NUMBER).doesNotContain(CVV);
    }

    @Test
    void shouldNotExposeCardNumberAndCvvInCardPaymentDataToString() {
        // given
        CardPaymentData data = SampleRequests.cardPayment(CARD_NUMBER, CVV);

        // when
        String text = data.toString();

        // then
        assertThat(text).doesNotContain(CARD_NUMBER).doesNotContain(CVV);
    }

    @Test
    void shouldNotExposeCardDataInCardPayRequestBodyToString() {
        // given
        Przelewy24CardPayBody body = new Przelewy24CardPayBody("token", CARD_NUMBER, "122030", CVV, "Jan Kowalski");

        // when
        String text = body.toString();

        // then
        assertThat(text).doesNotContain(CARD_NUMBER).doesNotContain(CVV);
    }

    @Test
    void shouldNotExposeBlikCodeInToString() {
        // given
        BlikCodeChargeData data = BlikCodeChargeData.builder().token(TransactionToken.of("token")).blikCode("777123").build();

        // when
        String text = data.toString();

        // then
        assertThat(text).doesNotContain("777123");
    }

    @Test
    void shouldNotExposeCustomerDataInTransactionDetailsToString() {
        // given
        TransactionDetails details = new TransactionDetails(OrderId.of(987654321L), "session-1", TransactionStatus.of(2), 2,
                new BigDecimal("12.34"), "PLN", "p24-A1", "202612121200", "202612121201", "jan@example.com", "account-md5",
                154, "Order 1", "Jan Kowalski", "Prosta 1", "Warszawa", "00-001", 0L, "0");

        // when
        String text = details.toString();

        // then
        assertThat(text)
                .contains("session-1", "987654321")
                .doesNotContain("jan@example.com", "account-md5", "Jan Kowalski", "Prosta 1", "Warszawa", "00-001");
    }

    @Test
    void shouldNotExposeCardReferenceInCardInfoToString() {
        // given
        CardInfo info = new CardInfo("card-ref-id", 411111, "************1111", "VISA", "122030", "card-hash");

        // when
        String text = info.toString();

        // then
        assertThat(text)
                .contains("************1111")
                .doesNotContain("card-ref-id", "card-hash");
    }

    @Test
    void shouldNotExposeCardReferenceInCardPaymentNotificationToString() {
        // given
        CardPaymentNotification notification = new CardPaymentNotification(1234, true, 241, "card-ref-id", 987654321L, "session-1",
                411111, "************1111", "122030", "card-hash", "PL", 0, true, "signature");

        // when
        String text = notification.toString();

        // then
        assertThat(text)
                .contains("session-1")
                .doesNotContain("card-ref-id", "card-hash", "signature");
    }

    @Test
    void shouldNotExposeEmailAndAliasInBlikAliasUpdateNotificationToString() {
        // given
        BlikAliasUpdateNotification notification = new BlikAliasUpdateNotification("jan@example.com", "customer-alias", "UID", "REGISTERED");

        // when
        String text = notification.toString();

        // then
        assertThat(text)
                .contains("REGISTERED")
                .doesNotContain("jan@example.com", "customer-alias");
    }

    @Test
    void shouldKeepCardExpiryInCardPaymentData() {
        // when
        CardPaymentData data = SampleRequests.cardPayment(CARD_NUMBER, CVV);

        // then
        assertThat(data.getExpiryDate()).isEqualTo(YearMonth.of(2030, 12));
    }
}

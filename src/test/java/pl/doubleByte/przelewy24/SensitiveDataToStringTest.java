package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.facade.BlikCodeChargeData;
import pl.doubleByte.przelewy24.facade.CardPaymentData;
import pl.doubleByte.przelewy24.facade.TransactionToken;
import pl.doubleByte.przelewy24.models.Card;
import pl.doubleByte.przelewy24.models.SchemeToken;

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
    void shouldKeepCardExpiryInCardPaymentData() {
        // when
        CardPaymentData data = SampleRequests.cardPayment(CARD_NUMBER, CVV);

        // then
        assertThat(data.getExpiryDate()).isEqualTo(YearMonth.of(2030, 12));
    }
}

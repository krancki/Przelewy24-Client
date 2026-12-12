package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.models.MerchantId;
import pl.doubleByte.przelewy24.models.PosId;

import static org.assertj.core.api.Assertions.assertThat;

class Przelewy24CheckSumCalculatorTest {

    // Expected values computed independently with SHA-384 over json_encode(..., JSON_UNESCAPED_UNICODE | JSON_UNESCAPED_SLASHES)
    private static final String REGISTRATION_SIGN = "1d4b36670a57e0235a2331f837b8fd0dca9985ef42e77c923709e0cb1192e06b58d97e7cb823d2a78b7be852817d2b84";
    private static final String VERIFICATION_SIGN = "80d44ecdc95496bfabe7dabc9949a0128698a64cd6af468053986d53ea6860f60ef16714663b733ca41e7ee1d4a3fd1b";

    private final Przelewy24CheckSumCalculator calculator = new Przelewy24CheckSumCalculator(
            new MerchantId(SamplePrzelewy24Properties.MERCHANT_ID),
            new PosId(SamplePrzelewy24Properties.POS_ID),
            SamplePrzelewy24Properties.CRC
    );

    @Test
    void shouldCalculateRegistrationSign() {
        // when
        String sign = calculator.calculateCheckSumForRegistryTransaction("session-1", 1234, "PLN");

        // then
        assertThat(sign).isEqualTo(REGISTRATION_SIGN);
    }

    @Test
    void shouldCalculateVerificationSign() {
        // when
        String sign = calculator.calculateCheckSumForVerifyTransaction("session-1", 987654321L, 1234, "PLN");

        // then
        assertThat(sign).isEqualTo(VERIFICATION_SIGN);
    }

    @Test
    void shouldCalculatePaymentNotificationSign() {
        // when
        String sign = calculator.calculateCheckSumForPaymentNotification(SampleNotifications.paymentNotification());

        // then
        assertThat(sign).isEqualTo(SampleNotifications.PAYMENT_NOTIFICATION_SIGN);
    }

    @Test
    void shouldCalculateRefundNotificationSign() {
        // when
        String sign = calculator.calculateCheckSumForRefundNotification(SampleNotifications.refundNotification());

        // then
        assertThat(sign).isEqualTo(SampleNotifications.REFUND_NOTIFICATION_SIGN);
    }

    @Test
    void shouldCalculateCardPaymentNotificationSign() {
        // when
        String sign = calculator.calculateCheckSumForCardPaymentNotification(SampleNotifications.cardPaymentNotification());

        // then
        assertThat(sign).isEqualTo(SampleNotifications.CARD_PAYMENT_NOTIFICATION_SIGN);
    }

    @Test
    void shouldCalculateCardPaymentFailureNotificationSign() {
        // when
        String sign = calculator.calculateCheckSumForCardPaymentFailureNotification(SampleNotifications.cardPaymentFailureNotification());

        // then
        assertThat(sign).isEqualTo(SampleNotifications.CARD_PAYMENT_FAILURE_NOTIFICATION_SIGN);
    }
}

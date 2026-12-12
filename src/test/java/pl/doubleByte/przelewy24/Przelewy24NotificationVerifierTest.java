package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.facade.CardPaymentNotification;
import pl.doubleByte.przelewy24.facade.PaymentNotification;

import static org.assertj.core.api.Assertions.assertThat;

class Przelewy24NotificationVerifierTest {

    private final Przelewy24NotificationVerifier verifier = new Przelewy24NotificationVerifier(SamplePrzelewy24Properties.sample());

    @Test
    void shouldAcceptPaymentNotificationWithValidSign() {
        // when
        boolean valid = verifier.isValid(SampleNotifications.paymentNotification());

        // then
        assertThat(valid).isTrue();
    }

    @Test
    void shouldAcceptSignWrittenInUpperCase() {
        // given
        PaymentNotification notification = SampleNotifications.paymentNotification(1234, SampleNotifications.PAYMENT_NOTIFICATION_SIGN.toUpperCase());

        // when
        boolean valid = verifier.isValid(notification);

        // then
        assertThat(valid).isTrue();
    }

    @Test
    void shouldRejectPaymentNotificationWithTamperedAmount() {
        // given
        PaymentNotification notification = SampleNotifications.paymentNotification(1, SampleNotifications.PAYMENT_NOTIFICATION_SIGN);

        // when
        boolean valid = verifier.isValid(notification);

        // then
        assertThat(valid).isFalse();
    }

    @Test
    void shouldRejectPaymentNotificationWithoutSign() {
        // given
        PaymentNotification notification = SampleNotifications.paymentNotification(1234, null);

        // when
        boolean valid = verifier.isValid(notification);

        // then
        assertThat(valid).isFalse();
    }

    @Test
    void shouldRejectPaymentNotificationForOtherMerchant() {
        // when
        boolean valid = verifier.isValid(SampleNotifications.paymentNotificationForMerchant(99999));

        // then
        assertThat(valid).isFalse();
    }

    @Test
    void shouldRejectNullNotification() {
        // when
        boolean valid = verifier.isValid((PaymentNotification) null);

        // then
        assertThat(valid).isFalse();
    }

    @Test
    void shouldAcceptRefundNotificationWithValidSign() {
        // when
        boolean valid = verifier.isValid(SampleNotifications.refundNotification());

        // then
        assertThat(valid).isTrue();
    }

    @Test
    void shouldRejectRefundNotificationWithTamperedStatus() {
        // when
        boolean valid = verifier.isValid(SampleNotifications.refundNotification(1));

        // then
        assertThat(valid).isFalse();
    }

    @Test
    void shouldAcceptCardPaymentNotificationWithValidSign() {
        // when
        boolean valid = verifier.isValid(SampleNotifications.cardPaymentNotification());

        // then
        assertThat(valid).isTrue();
    }

    @Test
    void shouldRejectCardPaymentNotificationWithTamperedRisk() {
        // given
        CardPaymentNotification valid = SampleNotifications.cardPaymentNotification();
        CardPaymentNotification tampered = new CardPaymentNotification(valid.amount(), valid.threeDs(), valid.method(),
                valid.refId(), valid.orderId(), valid.sessionId(), valid.bin(), valid.maskedCCNumber(), valid.ccExp(),
                valid.hash(), valid.cardCountry(), 2, valid.liabilityshift(), valid.sign());

        // when
        boolean result = verifier.isValid(tampered);

        // then
        assertThat(result).isFalse();
    }

    @Test
    void shouldAcceptCardPaymentFailureNotificationWithValidSign() {
        // when
        boolean valid = verifier.isValid(SampleNotifications.cardPaymentFailureNotification());

        // then
        assertThat(valid).isTrue();
    }
}

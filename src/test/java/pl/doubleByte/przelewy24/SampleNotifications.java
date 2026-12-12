package pl.doubleByte.przelewy24;

import pl.doubleByte.przelewy24.facade.CardPaymentFailureNotification;
import pl.doubleByte.przelewy24.facade.CardPaymentNotification;
import pl.doubleByte.przelewy24.facade.PaymentNotification;
import pl.doubleByte.przelewy24.facade.RefundNotification;

final class SampleNotifications {

    static final String PAYMENT_NOTIFICATION_SIGN = "af97fc151853154d744737d3638b093c14df574a3c49990745cfce4cc98767f2bc980ec4c65c5f2dff0f42c0b4379266";
    static final String REFUND_NOTIFICATION_SIGN = "c67bb3ac0413dc50576ee813154dd49a7a1dedcd3b0796fa33aee56184e07862dec5eac953528cbd8f4bb069a3d0a583";
    static final String CARD_PAYMENT_NOTIFICATION_SIGN = "92312eed658fbfbf46beba3cbc413319eca151057e100752666592b1300fe697bc28cf022c494b8c7ab0cd9dd54f9b6d";
    static final String CARD_PAYMENT_FAILURE_NOTIFICATION_SIGN = "3f947dec5ee431f70da9578ece36f6c04fafa08fbacb918c1fc874c64241cd42a2483210a0fda73242381a16b2833c91";

    private SampleNotifications() {
    }

    static PaymentNotification paymentNotification() {
        return paymentNotification(1234, PAYMENT_NOTIFICATION_SIGN);
    }

    static PaymentNotification paymentNotification(int amount, String sign) {
        return new PaymentNotification(
                SamplePrzelewy24Properties.MERCHANT_ID,
                SamplePrzelewy24Properties.POS_ID,
                "session-1",
                amount,
                1234,
                "PLN",
                987654321L,
                154,
                "p24-A1-B2-C3",
                sign
        );
    }

    static PaymentNotification paymentNotificationForMerchant(int merchantId) {
        return new PaymentNotification(merchantId, SamplePrzelewy24Properties.POS_ID, "session-1", 1234, 1234, "PLN",
                987654321L, 154, "p24-A1-B2-C3", PAYMENT_NOTIFICATION_SIGN);
    }

    static RefundNotification refundNotification() {
        return refundNotification(0);
    }

    static RefundNotification refundNotification(int status) {
        return new RefundNotification(
                987654321L,
                "session-1",
                SamplePrzelewy24Properties.MERCHANT_ID,
                "request-1",
                "refunds-1",
                500,
                "PLN",
                1765530000L,
                status,
                REFUND_NOTIFICATION_SIGN
        );
    }

    static CardPaymentNotification cardPaymentNotification() {
        return new CardPaymentNotification(1234, true, 218, "ref-1", 987654321L, "session-1", 411111,
                "xxxx-1111", "122030", "card-hash", "PL", 0, true, CARD_PAYMENT_NOTIFICATION_SIGN);
    }

    static CardPaymentFailureNotification cardPaymentFailureNotification() {
        return new CardPaymentFailureNotification(1234, false, 218, 987654321L, "session-1", "err-1",
                "Odmowa banku", CARD_PAYMENT_FAILURE_NOTIFICATION_SIGN);
    }
}

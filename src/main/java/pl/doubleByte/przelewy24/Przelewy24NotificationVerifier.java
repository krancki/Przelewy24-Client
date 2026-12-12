package pl.doubleByte.przelewy24;

import pl.doubleByte.przelewy24.facade.CardPaymentFailureNotification;
import pl.doubleByte.przelewy24.facade.CardPaymentNotification;
import pl.doubleByte.przelewy24.facade.PaymentNotification;
import pl.doubleByte.przelewy24.facade.RefundNotification;
import pl.doubleByte.przelewy24.models.MerchantDetails;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

public class Przelewy24NotificationVerifier {

    private final MerchantDetails merchantDetails;
    private final Przelewy24CheckSumCalculator checkSumCalculator;

    public Przelewy24NotificationVerifier(Przelewy24Properties properties) {
        this.merchantDetails = properties.getMerchantDetails();
        this.checkSumCalculator = new Przelewy24CheckSumCalculator(
                merchantDetails.getMerchantId(),
                merchantDetails.getPosId(),
                properties.getCrc()
        );
    }

    public boolean isValid(PaymentNotification notification) {
        if (notification == null || notification.sign() == null) {
            return false;
        }
        if (isOtherMerchant(notification.merchantId()) || notification.posId() != merchantDetails.getPosId().getValue()) {
            return false;
        }
        return signsMatch(checkSumCalculator.calculateCheckSumForPaymentNotification(notification), notification.sign());
    }

    public boolean isValid(RefundNotification notification) {
        if (notification == null || notification.sign() == null) {
            return false;
        }
        if (isOtherMerchant(notification.merchantId())) {
            return false;
        }
        return signsMatch(checkSumCalculator.calculateCheckSumForRefundNotification(notification), notification.sign());
    }

    public boolean isValid(CardPaymentNotification notification) {
        if (notification == null || notification.sign() == null) {
            return false;
        }
        return signsMatch(checkSumCalculator.calculateCheckSumForCardPaymentNotification(notification), notification.sign());
    }

    public boolean isValid(CardPaymentFailureNotification notification) {
        if (notification == null || notification.sign() == null) {
            return false;
        }
        return signsMatch(checkSumCalculator.calculateCheckSumForCardPaymentFailureNotification(notification), notification.sign());
    }

    private boolean isOtherMerchant(int merchantId) {
        return merchantId != merchantDetails.getMerchantId().getValue();
    }

    private static boolean signsMatch(String expected, String actual) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.US_ASCII),
                actual.toLowerCase(Locale.ROOT).getBytes(StandardCharsets.US_ASCII)
        );
    }
}

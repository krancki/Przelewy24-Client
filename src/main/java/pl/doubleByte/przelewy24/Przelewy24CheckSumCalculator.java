package pl.doubleByte.przelewy24;

import lombok.RequiredArgsConstructor;
import pl.doubleByte.przelewy24.facade.CardPaymentFailureNotification;
import pl.doubleByte.przelewy24.facade.CardPaymentNotification;
import pl.doubleByte.przelewy24.facade.PaymentNotification;
import pl.doubleByte.przelewy24.facade.RefundNotification;
import pl.doubleByte.przelewy24.models.MerchantId;
import pl.doubleByte.przelewy24.models.PosId;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

@RequiredArgsConstructor
class Przelewy24CheckSumCalculator {

    private final MerchantId merchantId;
    private final PosId posId;
    private final String crcKey;

    String calculateCheckSumForRegistryTransaction(String sessionId, int amount, String currency) {
        return calculateChecksum(Przelewy24SignatureJson.create()
                .add("sessionId", sessionId)
                .add("merchantId", merchantId.getValue())
                .add("amount", amount)
                .add("currency", currency)
                .add("crc", crcKey)
                .build());
    }

    String calculateCheckSumForVerifyTransaction(String sessionId, long orderId, int amount, String currency) {
        return calculateChecksum(Przelewy24SignatureJson.create()
                .add("sessionId", sessionId)
                .add("orderId", orderId)
                .add("amount", amount)
                .add("currency", currency)
                .add("crc", crcKey)
                .build());
    }

    String calculateCheckSumForPaymentNotification(PaymentNotification notification) {
        return calculateChecksum(Przelewy24SignatureJson.create()
                .add("merchantId", merchantId.getValue())
                .add("posId", posId.getValue())
                .add("sessionId", notification.sessionId())
                .add("amount", notification.amount())
                .add("originAmount", notification.originAmount())
                .add("currency", notification.currency())
                .add("orderId", notification.orderId())
                .add("methodId", notification.methodId())
                .add("statement", notification.statement())
                .add("crc", crcKey)
                .build());
    }

    String calculateCheckSumForRefundNotification(RefundNotification notification) {
        return calculateChecksum(Przelewy24SignatureJson.create()
                .add("orderId", notification.orderId())
                .add("sessionId", notification.sessionId())
                .add("refundsUuid", notification.refundsUuid())
                .add("merchantId", merchantId.getValue())
                .add("amount", notification.amount())
                .add("currency", notification.currency())
                .add("status", notification.status())
                .add("crc", crcKey)
                .build());
    }

    String calculateCheckSumForCardPaymentNotification(CardPaymentNotification notification) {
        return calculateChecksum(Przelewy24SignatureJson.create()
                .add("amount", notification.amount())
                .add("3ds", notification.threeDs())
                .add("method", notification.method())
                .add("refId", notification.refId())
                .add("orderId", notification.orderId())
                .add("sessionId", notification.sessionId())
                .add("bin", notification.bin())
                .add("maskedCCNumber", notification.maskedCCNumber())
                .add("ccExp", notification.ccExp())
                .add("hash", notification.hash())
                .add("cardCountry", notification.cardCountry())
                .add("risk", notification.risk())
                .add("liabilityshift", notification.liabilityshift())
                .add("crc", crcKey)
                .build());
    }

    String calculateCheckSumForCardPaymentFailureNotification(CardPaymentFailureNotification notification) {
        return calculateChecksum(Przelewy24SignatureJson.create()
                .add("amount", notification.amount())
                .add("3ds", notification.threeDs())
                .add("method", notification.method())
                .add("orderId", notification.orderId())
                .add("sessionId", notification.sessionId())
                .add("errorCode", notification.errorCode())
                .add("errorMessage", notification.errorMessage())
                .add("crc", crcKey)
                .build());
    }

    private static String calculateChecksum(String json) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-384").digest(json.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                hexString.append(String.format("%02x", b));
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

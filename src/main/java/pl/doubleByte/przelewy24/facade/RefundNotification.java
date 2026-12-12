package pl.doubleByte.przelewy24.facade;

public record RefundNotification(
        long orderId,
        String sessionId,
        int merchantId,
        String requestId,
        String refundsUuid,
        int amount,
        String currency,
        long timestamp,
        int status,
        String sign
) {
}

package pl.doubleByte.przelewy24.facade;

public record PaymentNotification(
        int merchantId,
        int posId,
        String sessionId,
        int amount,
        int originAmount,
        String currency,
        long orderId,
        int methodId,
        String statement,
        String sign
) {
}

package pl.doubleByte.przelewy24.facade;

import java.math.BigDecimal;
import java.util.List;

public record RefundDetails(
        OrderId orderId,
        String sessionId,
        BigDecimal amount,
        String currency,
        List<Refund> refunds
) {

    public record Refund(
            long batchId,
            String requestId,
            String date,
            String login,
            String description,
            int status,
            BigDecimal amount
    ) {
    }
}

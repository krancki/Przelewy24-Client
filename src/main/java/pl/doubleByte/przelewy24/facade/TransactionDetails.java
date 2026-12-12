package pl.doubleByte.przelewy24.facade;

import java.math.BigDecimal;

public record TransactionDetails(
        OrderId orderId,
        String sessionId,
        TransactionStatus status,
        BigDecimal amount,
        String currency,
        String statement,
        String date,
        String dateOfTransaction,
        String clientEmail,
        String accountMD5,
        int paymentMethod,
        String description,
        String clientName,
        String clientAddress,
        String clientCity,
        String clientPostcode,
        long batchId,
        String fee
) {
}

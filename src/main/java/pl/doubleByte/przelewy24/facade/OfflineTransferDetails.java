package pl.doubleByte.przelewy24.facade;

import java.math.BigDecimal;

public record OfflineTransferDetails(
        OrderId orderId,
        String sessionId,
        BigDecimal amount,
        String statement,
        String iban,
        String ibanOwner,
        String ibanOwnerAddress
) {
}

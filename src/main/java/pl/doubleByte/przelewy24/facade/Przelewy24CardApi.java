package pl.doubleByte.przelewy24.facade;

import java.util.Optional;

public interface Przelewy24CardApi {

    Optional<CardInfo> findCardInfo(OrderId orderId);

    CardChargeResult chargeCard(TransactionToken transactionToken);

    CardChargeResult chargeCardWith3ds(TransactionToken transactionToken);

    CardChargeResult payByCard(CardPaymentData cardPaymentData);
}

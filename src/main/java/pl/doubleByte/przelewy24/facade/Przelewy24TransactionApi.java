package pl.doubleByte.przelewy24.facade;

import pl.doubleByte.przelewy24.models.PaymentPurchaseId;

import java.util.Optional;

public interface Przelewy24TransactionApi {

    PaymentToken registryNewTransfer(RegistryTransferData registryTransferData);

    PaymentToken registryNewSplitPaymentTransfer(SplitPaymentTransferData splitPaymentTransferData);

    OfflineTransferDetails registryOfflineTransfer(TransactionToken transactionToken);

    PaymentVerificationStatus verifyPayment(VerificationData verificationData);

    PaymentRefundStatus refundPayment(RefundPaymentData verificationData);

    boolean hasApiAccess();

    Optional<TransactionDetails> findTransaction(PaymentPurchaseId purchaseId);

    Optional<RefundDetails> findRefunds(OrderId orderId);
}

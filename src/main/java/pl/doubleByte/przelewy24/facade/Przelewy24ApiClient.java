package pl.doubleByte.przelewy24.facade;

import pl.doubleByte.przelewy24.models.PaymentPurchaseId;

import java.util.List;
import java.util.Optional;

public interface Przelewy24ApiClient {

    PaymentToken registryNewTransfer(RegistryTransferData registryTransferData);

    PaymentToken registryNewSplitPaymentTransfer(SplitPaymentTransferData splitPaymentTransferData);

    OfflineTransferDetails registryOfflineTransfer(TransactionToken transactionToken);

    PaymentVerificationStatus verifyPayment(VerificationData verificationData);

    PaymentRefundStatus refundPayment(RefundPaymentData verificationData);

    boolean hasApiAccess();

    List<PaymentMethodInfo> getPaymentMethods(PaymentMethodsQuery query);

    Optional<TransactionDetails> findTransaction(PaymentPurchaseId purchaseId);

    Optional<RefundDetails> findRefunds(OrderId orderId);

    Optional<CardInfo> findCardInfo(OrderId orderId);

    CardChargeResult chargeCard(TransactionToken transactionToken);

    CardChargeResult chargeCardWith3ds(TransactionToken transactionToken);

    CardChargeResult payByCard(CardPaymentData cardPaymentData);

    BlikChargeResult chargeBlikByCode(BlikCodeChargeData blikCodeChargeData);

    BlikChargeResult chargeBlikByAlias(BlikAliasChargeData blikAliasChargeData);

    List<BlikAliasInfo> getBlikAliasesByEmail(String email);

    List<BlikAliasInfo> getCustomBlikAliasesByEmail(String email);

    TransactionHistoryPage getTransactionHistory(TransactionHistoryQuery query);

    TransactionHistoryPage getTransactionHistory(ReportPageToken nextPageToken);

    BatchDetailsPage getBatchDetails(BatchId batchId);

    BatchDetailsPage getBatchDetails(ReportPageToken nextPageToken);
}

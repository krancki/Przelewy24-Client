package pl.doubleByte.przelewy24;

import lombok.extern.slf4j.Slf4j;
import pl.doubleByte.przelewy24.facade.*;
import pl.doubleByte.przelewy24.models.PaymentPurchaseId;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Slf4j
public class InMemoryPrzelewy24ApiClient implements Przelewy24ApiClient {

    private static final String STUB_PAYMENT_URL = "https://przelewy24.pl/token";

    @Override
    public PaymentToken registryNewTransfer(RegistryTransferData registryTransferData) {
        log.info("New transfer registered for purchase {} in stubbed repository (not real service)", registryTransferData.getPurchaseId().getValue());
        return new PaymentToken(UUID.randomUUID().toString(), STUB_PAYMENT_URL);
    }

    @Override
    public PaymentToken registryNewSplitPaymentTransfer(SplitPaymentTransferData splitPaymentTransferData) {
        log.info("New split payment transfer registered for purchase {} in stubbed repository (not real service)", splitPaymentTransferData.getPurchaseId().getValue());
        return new PaymentToken(UUID.randomUUID().toString(), STUB_PAYMENT_URL);
    }

    @Override
    public OfflineTransferDetails registryOfflineTransfer(TransactionToken transactionToken) {
        log.info("Offline transfer registered in stubbed repository (not real service)");
        return new OfflineTransferDetails(newOrderId(), transactionToken.getValue(), null, "P24-STUB", null, null, null);
    }

    @Override
    public PaymentVerificationStatus verifyPayment(VerificationData verificationData) {
        log.info("Payment verification for purchase {} in stubbed repository (not real service)", verificationData.getPurchaseId());
        return PaymentVerificationStatus.SUCCESS;
    }

    @Override
    public PaymentRefundStatus refundPayment(RefundPaymentData verificationData) {
        log.info("Payment refund {} in stubbed repository (not real service)", verificationData.getRequestId().getValue());
        return PaymentRefundStatus.success();
    }

    @Override
    public boolean hasApiAccess() {
        return true;
    }

    @Override
    public PaymentMethods getPaymentMethods(PaymentMethodsQuery query) {
        return new PaymentMethods(List.of(), List.of());
    }

    @Override
    public Optional<TransactionDetails> findTransaction(PaymentPurchaseId purchaseId) {
        return Optional.empty();
    }

    @Override
    public Optional<RefundDetails> findRefunds(OrderId orderId) {
        return Optional.empty();
    }

    @Override
    public Optional<CardInfo> findCardInfo(OrderId orderId) {
        return Optional.empty();
    }

    @Override
    public CardChargeResult chargeCard(TransactionToken transactionToken) {
        log.info("Card charge in stubbed repository (not real service)");
        return CardChargeResult.completed(newOrderId());
    }

    @Override
    public CardChargeResult chargeCardWith3ds(TransactionToken transactionToken) {
        log.info("Card charge with 3DS in stubbed repository (not real service)");
        return CardChargeResult.completed(newOrderId());
    }

    @Override
    public CardChargeResult payByCard(CardPaymentData cardPaymentData) {
        log.info("Card payment in stubbed repository (not real service)");
        return CardChargeResult.completed(newOrderId());
    }

    @Override
    public BlikChargeResult chargeBlikByCode(BlikCodeChargeData blikCodeChargeData) {
        log.info("BLIK charge by code in stubbed repository (not real service)");
        return new BlikChargeResult(newOrderId(), "success");
    }

    @Override
    public BlikChargeResult chargeBlikByAlias(BlikAliasChargeData blikAliasChargeData) {
        log.info("BLIK charge by alias in stubbed repository (not real service)");
        return new BlikChargeResult(newOrderId(), "success");
    }

    @Override
    public List<BlikAliasInfo> getBlikAliasesByEmail(String email) {
        return List.of();
    }

    @Override
    public List<BlikAliasInfo> getCustomBlikAliasesByEmail(String email) {
        return List.of();
    }

    @Override
    public TransactionHistoryPage getTransactionHistory(TransactionHistoryQuery query) {
        return new TransactionHistoryPage(List.of(), List.of(), null);
    }

    @Override
    public TransactionHistoryPage getTransactionHistory(ReportPageToken nextPageToken) {
        return new TransactionHistoryPage(List.of(), List.of(), null);
    }

    @Override
    public BatchDetailsPage getBatchDetails(BatchId batchId) {
        return new BatchDetailsPage(List.of(), null, null);
    }

    @Override
    public BatchDetailsPage getBatchDetails(ReportPageToken nextPageToken) {
        return new BatchDetailsPage(List.of(), null, null);
    }

    private static OrderId newOrderId() {
        return OrderId.of(ThreadLocalRandom.current().nextLong(1, Long.MAX_VALUE));
    }
}

package pl.doubleByte.przelewy24;

import pl.doubleByte.przelewy24.facade.*;
import pl.doubleByte.przelewy24.models.PaymentPurchaseId;
import tools.jackson.databind.ObjectMapper;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

class DefaultPrzelewy24ApiApiClient implements Przelewy24ApiClient {

    private final Przelewy24TransactionApi transactions;
    private final Przelewy24PaymentMethodsApi paymentMethods;
    private final Przelewy24CardApi cards;
    private final Przelewy24BlikApi blik;
    private final Przelewy24ReportApi reports;

    DefaultPrzelewy24ApiApiClient(
            HttpClient httpClient,
            Przelewy24Properties properties,
            ObjectMapper objectMapper,
            Duration requestTimeout
    ) {
        Przelewy24HttpTransport transport = new Przelewy24HttpTransport(httpClient, objectMapper, properties, requestTimeout);
        Przelewy24RequestBodyMapper requestBodyMapper = new Przelewy24RequestBodyMapper(new Przelewy24CheckSumCalculator(
                properties.getMerchantDetails().getMerchantId(),
                properties.getMerchantDetails().getPosId(),
                properties.getCrc()
        ));
        this.transactions = new Przelewy24TransactionClient(transport, requestBodyMapper, properties, new Przelewy24PaymentUrlCreator(properties));
        this.paymentMethods = new Przelewy24PaymentMethodsClient(transport);
        this.cards = new Przelewy24CardClient(transport, requestBodyMapper);
        this.blik = new Przelewy24BlikClient(transport, requestBodyMapper);
        this.reports = new Przelewy24ReportClient(transport);
    }

    @Override
    public PaymentToken registryNewTransfer(RegistryTransferData registryTransferData) {
        return transactions.registryNewTransfer(registryTransferData);
    }

    @Override
    public PaymentToken registryNewSplitPaymentTransfer(SplitPaymentTransferData splitPaymentTransferData) {
        return transactions.registryNewSplitPaymentTransfer(splitPaymentTransferData);
    }

    @Override
    public OfflineTransferDetails registryOfflineTransfer(TransactionToken transactionToken) {
        return transactions.registryOfflineTransfer(transactionToken);
    }

    @Override
    public PaymentVerificationStatus verifyPayment(VerificationData verificationData) {
        return transactions.verifyPayment(verificationData);
    }

    @Override
    public PaymentRefundStatus refundPayment(RefundPaymentData verificationData) {
        return transactions.refundPayment(verificationData);
    }

    @Override
    public boolean hasApiAccess() {
        return transactions.hasApiAccess();
    }

    @Override
    public Optional<TransactionDetails> findTransaction(PaymentPurchaseId purchaseId) {
        return transactions.findTransaction(purchaseId);
    }

    @Override
    public Optional<RefundDetails> findRefunds(OrderId orderId) {
        return transactions.findRefunds(orderId);
    }

    @Override
    public PaymentMethods getPaymentMethods(PaymentMethodsQuery query) {
        return paymentMethods.getPaymentMethods(query);
    }

    @Override
    public Optional<CardInfo> findCardInfo(OrderId orderId) {
        return cards.findCardInfo(orderId);
    }

    @Override
    public CardChargeResult chargeCard(TransactionToken transactionToken) {
        return cards.chargeCard(transactionToken);
    }

    @Override
    public CardChargeResult chargeCardWith3ds(TransactionToken transactionToken) {
        return cards.chargeCardWith3ds(transactionToken);
    }

    @Override
    public CardChargeResult payByCard(CardPaymentData cardPaymentData) {
        return cards.payByCard(cardPaymentData);
    }

    @Override
    public BlikChargeResult chargeBlikByCode(BlikCodeChargeData blikCodeChargeData) {
        return blik.chargeBlikByCode(blikCodeChargeData);
    }

    @Override
    public BlikChargeResult chargeBlikByAlias(BlikAliasChargeData blikAliasChargeData) {
        return blik.chargeBlikByAlias(blikAliasChargeData);
    }

    @Override
    public List<BlikAliasInfo> getBlikAliasesByEmail(String email) {
        return blik.getBlikAliasesByEmail(email);
    }

    @Override
    public List<BlikAliasInfo> getCustomBlikAliasesByEmail(String email) {
        return blik.getCustomBlikAliasesByEmail(email);
    }

    @Override
    public TransactionHistoryPage getTransactionHistory(TransactionHistoryQuery query) {
        return reports.getTransactionHistory(query);
    }

    @Override
    public TransactionHistoryPage getTransactionHistory(ReportPageToken nextPageToken) {
        return reports.getTransactionHistory(nextPageToken);
    }

    @Override
    public BatchDetailsPage getBatchDetails(BatchId batchId) {
        return reports.getBatchDetails(batchId);
    }

    @Override
    public BatchDetailsPage getBatchDetails(ReportPageToken nextPageToken) {
        return reports.getBatchDetails(nextPageToken);
    }
}

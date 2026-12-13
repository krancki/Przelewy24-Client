package pl.doubleByte.przelewy24;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import pl.doubleByte.przelewy24.facade.*;
import pl.doubleByte.przelewy24.models.PaymentPurchaseId;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static pl.doubleByte.przelewy24.Przelewy24ResponseValues.orEmpty;
import static pl.doubleByte.przelewy24.Przelewy24ResponseValues.orZero;
import static pl.doubleByte.przelewy24.Przelewy24ResponseValues.toMajorUnits;

@Slf4j
class Przelewy24TransactionClient implements Przelewy24TransactionApi {

    private static final String REGISTRY_ENDPOINT = "/api/v1/transaction/register";
    private static final String SPLIT_PAYMENT_REGISTRY_ENDPOINT = "/api/v1/transaction/register/splitpayment";
    private static final String OFFLINE_REGISTRY_ENDPOINT = "/api/v1/transaction/registerOffline";
    private static final String VERIFY_ENDPOINT = "/api/v1/transaction/verify";
    private static final String REFUND_ENDPOINT = "/api/v1/transaction/refund";
    private static final String TEST_ACCESS_ENDPOINT = "/api/v1/testAccess";
    private static final String TRANSACTION_BY_SESSION_ID_ENDPOINT = "/api/v1/transaction/by/sessionId/";
    private static final String REFUND_BY_ORDER_ID_ENDPOINT = "/api/v1/refund/by/orderId/";

    private final Przelewy24HttpTransport transport;
    private final Przelewy24RequestBodyMapper requestBodyMapper;
    private final Przelewy24Properties properties;
    private final PaymentUrlCreator paymentUrlCreator;

    Przelewy24TransactionClient(Przelewy24HttpTransport transport, Przelewy24RequestBodyMapper requestBodyMapper,
                                Przelewy24Properties properties, PaymentUrlCreator paymentUrlCreator) {
        this.transport = transport;
        this.requestBodyMapper = requestBodyMapper;
        this.properties = properties;
        this.paymentUrlCreator = paymentUrlCreator;
    }

    @Override
    public PaymentToken registryNewTransfer(RegistryTransferData registryTransferData) {
        Przelewy24ReqistryTransactionBody requestBody = requestBodyMapper.prepareRegistryTransaction(registryTransferData, properties);
        return registerTransaction("transaction registration", REGISTRY_ENDPOINT, requestBody, Przelewy24ServiceAvailability.ENABLED_BY_DEFAULT);
    }

    @Override
    public PaymentToken registryNewSplitPaymentTransfer(SplitPaymentTransferData splitPaymentTransferData) {
        Przelewy24ReqistryTransactionBody requestBody = requestBodyMapper.prepareSplitPaymentTransaction(splitPaymentTransferData, properties);
        return registerTransaction("split payment registration", SPLIT_PAYMENT_REGISTRY_ENDPOINT, requestBody, Przelewy24ServiceAvailability.ENABLED_ON_REQUEST);
    }

    @Override
    public OfflineTransferDetails registryOfflineTransfer(TransactionToken transactionToken) {
        String operation = "offline transaction registration";
        HttpResponse<String> response = transport.post(operation, OFFLINE_REGISTRY_ENDPOINT, new Przelewy24TokenBody(transactionToken.getValue()));
        transport.requireSuccess(operation, response, Przelewy24ServiceAvailability.ENABLED_ON_REQUEST);
        OfflineTransferData data = transport.requirePresent(operation, response, transport.read(operation, response, OfflineTransferResponse.class).data());
        return new OfflineTransferDetails(
                OrderId.of(orZero(data.orderId())),
                data.sessionId(),
                toMajorUnits(data.amount()),
                data.statement(),
                data.iban(),
                data.ibanOwner(),
                data.ibanOwnerAddress()
        );
    }

    @Override
    public PaymentVerificationStatus verifyPayment(VerificationData verificationData) {
        String operation = "payment verification";
        Przelewy24VerifyPaymentBody requestBody = requestBodyMapper.preparePaymentVerificationBody(verificationData, properties);
        HttpResponse<String> response = transport.put(operation, VERIFY_ENDPOINT, requestBody);

        if (response.statusCode() == 400) {
            log.atWarn().log("Payment verification rejected by Przelewy24: {}", transport.extractErrorMessage(response));
            return PaymentVerificationStatus.FAILURE;
        }
        transport.requireSuccess(operation, response);
        PaymentVerificationResponse verificationResponse = transport.read(operation, response, PaymentVerificationResponse.class);
        if (verificationResponse.isSuccess()) {
            return PaymentVerificationStatus.SUCCESS;
        }
        return PaymentVerificationStatus.FAILURE;
    }

    @Override
    public PaymentRefundStatus refundPayment(RefundPaymentData verificationData) {
        String operation = "refund";
        Przelewy24RefundPaymentBody requestBody = requestBodyMapper.prepareRefundVerificationBody(verificationData, properties);
        HttpResponse<String> response = transport.post(operation, REFUND_ENDPOINT, requestBody);

        if (response.statusCode() == 201) {
            List<PaymentRefundDataResponse> confirmedRefunds = orEmpty(transport.read(operation, response, PaymentRefundResponse.class).data());
            int requestedRefunds = requestBody.refunds().size();
            if (confirmedRefunds.size() < requestedRefunds) {
                log.atError().log("Przelewy24 confirmed {} of {} requested refunds", confirmedRefunds.size(), requestedRefunds);
                return PaymentRefundStatus.fail("Przelewy24 confirmed " + confirmedRefunds.size() + " of " + requestedRefunds + " requested refunds");
            }
            if (confirmedRefunds.stream().allMatch(PaymentRefundDataResponse::status)) {
                return PaymentRefundStatus.success();
            }
            return PaymentRefundStatus.fail(confirmedRefunds.stream()
                    .filter(PaymentRefundDataResponse::isRejected)
                    .map(PaymentRefundDataResponse::message)
                    .collect(Collectors.joining(", ")));
        }

        if (response.statusCode() == 409) {
            PaymentRefundErrorResponse paymentRefundErrorResponse = transport.read(operation, response, PaymentRefundErrorResponse.class);
            String reason = orEmpty(paymentRefundErrorResponse.error()).stream()
                    .map(PaymentRefundDataResponse::message)
                    .collect(Collectors.joining(","));
            log.atError().log("Refund rejected by Przelewy24 with HTTP 409: {}", reason);
            return PaymentRefundStatus.fail(reason);
        }
        log.atError().log("Refund failed with HTTP {}: {}", response.statusCode(), transport.extractErrorMessage(response));
        return PaymentRefundStatus.fail("Refund failed. Check logs");
    }

    @Override
    public boolean hasApiAccess() {
        String operation = "access test";
        HttpResponse<String> response = transport.get(operation, TEST_ACCESS_ENDPOINT);
        if (response.statusCode() == 401) {
            return false;
        }
        transport.requireSuccess(operation, response);
        return Boolean.TRUE.equals(transport.read(operation, response, TestAccessResponse.class).data());
    }

    @Override
    public Optional<TransactionDetails> findTransaction(PaymentPurchaseId purchaseId) {
        String operation = "transaction lookup";
        HttpResponse<String> response = transport.get(operation, TRANSACTION_BY_SESSION_ID_ENDPOINT + Przelewy24HttpTransport.encode(purchaseId.getValue()));
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        transport.requireSuccess(operation, response);
        return Optional.of(transport.requirePresent(operation, response, transport.read(operation, response, TransactionResponse.class).data()).toTransactionDetails());
    }

    @Override
    public Optional<RefundDetails> findRefunds(OrderId orderId) {
        String operation = "refund lookup";
        HttpResponse<String> response = transport.get(operation, REFUND_BY_ORDER_ID_ENDPOINT + orderId.getValue());
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        transport.requireSuccess(operation, response, Przelewy24ServiceAvailability.ENABLED_ON_REQUEST);
        return Optional.of(transport.requirePresent(operation, response, transport.read(operation, response, RefundDetailsResponse.class).data()).toRefundDetails());
    }

    private PaymentToken registerTransaction(String operation, String path, Przelewy24ReqistryTransactionBody requestBody,
                                             Przelewy24ServiceAvailability availability) {
        HttpResponse<String> response = transport.post(operation, path, requestBody);
        transport.requireSuccess(operation, response, availability);
        RegistryToken data = transport.requirePresent(operation, response, transport.read(operation, response, RegistryTransactionResponse.class).data());
        String token = transport.requirePresent(operation, response, data.token());
        return new PaymentToken(token, paymentUrlCreator.createPaymentUrl(token));
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RegistryTransactionResponse(RegistryToken data, Integer responseCode) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RegistryToken(String token) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TestAccessResponse(Boolean data, String error) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record OfflineTransferResponse(OfflineTransferData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record OfflineTransferData(Long orderId, String sessionId, Long amount, String statement,
                                       String iban, String ibanOwner, String ibanOwnerAddress) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TransactionResponse(TransactionData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TransactionData(String statement, Long orderId, String sessionId, Integer status, Long amount, String currency,
                                   String date, String dateOfTransaction, String clientEmail, String accountMD5,
                                   Integer paymentMethod, String description, String clientName, String clientAddress,
                                   String clientCity, String clientPostcode, Long batchId, String fee) {

        TransactionDetails toTransactionDetails() {
            return new TransactionDetails(OrderId.of(orZero(orderId)), sessionId, TransactionStatus.of(orZero(status)), orZero(status), toMajorUnits(amount),
                    currency, statement, date, dateOfTransaction, clientEmail, accountMD5, orZero(paymentMethod), description,
                    clientName, clientAddress, clientCity, clientPostcode, orZero(batchId), fee);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RefundDetailsResponse(RefundDetailsData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RefundDetailsData(Long orderId, String sessionId, Long amount, String currency, List<RefundData> refunds) {

        RefundDetails toRefundDetails() {
            return new RefundDetails(OrderId.of(orZero(orderId)), sessionId, toMajorUnits(amount), currency,
                    orEmpty(refunds).stream().map(RefundData::toRefund).toList());
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RefundData(Long batchId, String requestId, String date, String login, String description, Integer status, Long amount) {

        RefundDetails.Refund toRefund() {
            return new RefundDetails.Refund(orZero(batchId), requestId, date, login, description, orZero(status), toMajorUnits(amount));
        }
    }
}

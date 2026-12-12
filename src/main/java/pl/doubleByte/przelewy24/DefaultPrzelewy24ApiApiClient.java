package pl.doubleByte.przelewy24;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.extern.slf4j.Slf4j;
import pl.doubleByte.przelewy24.facade.*;
import pl.doubleByte.przelewy24.models.PaymentPurchaseId;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.StringJoiner;
import java.util.stream.Collectors;

@Slf4j
public class DefaultPrzelewy24ApiApiClient implements Przelewy24ApiClient {

    private static final String API_REGISTRY_ENDPOINT = "/api/v1/transaction/register";
    private static final String API_SPLIT_PAYMENT_REGISTRY_ENDPOINT = "/api/v1/transaction/register/splitpayment";
    private static final String API_OFFLINE_REGISTRY_ENDPOINT = "/api/v1/transaction/registerOffline";
    private static final String API_VERIFY_ENDPOINT = "/api/v1/transaction/verify";
    private static final String API_REFUND_ENDPOINT = "/api/v1/transaction/refund";
    private static final String API_TEST_ACCESS_ENDPOINT = "/api/v1/testAccess";
    private static final String API_PAYMENT_METHODS_ENDPOINT = "/api/v1/payment/methods/";
    private static final String API_TRANSACTION_BY_SESSION_ID_ENDPOINT = "/api/v1/transaction/by/sessionId/";
    private static final String API_REFUND_BY_ORDER_ID_ENDPOINT = "/api/v1/refund/by/orderId/";
    private static final String API_CARD_INFO_ENDPOINT = "/api/v1/card/info/";
    private static final String API_CARD_CHARGE_ENDPOINT = "/api/v1/card/charge";
    private static final String API_CARD_CHARGE_WITH_3DS_ENDPOINT = "/api/v1/card/chargeWith3ds";
    private static final String API_CARD_PAY_ENDPOINT = "/api/v1/card/pay";
    private static final String API_BLIK_CHARGE_BY_CODE_ENDPOINT = "/api/v1/paymentMethod/blik/chargeByCode";
    private static final String API_BLIK_CHARGE_BY_ALIAS_ENDPOINT = "/api/v1/paymentMethod/blik/chargeByAlias";
    private static final String API_BLIK_ALIASES_BY_EMAIL_ENDPOINT = "/api/v1/paymentMethod/blik/getAliasesByEmail/";
    private static final String API_REPORT_HISTORY_ENDPOINT = "/api/v1/report/history";
    private static final String API_REPORT_BATCH_DETAILS_ENDPOINT = "/api/v1/report/batch/details";

    private static final Duration DEFAULT_REQUEST_TIMEOUT = Duration.ofSeconds(30);
    private static final int MAX_ERROR_MESSAGE_LENGTH = 300;
    private static final DateTimeFormatter REPORT_DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final Przelewy24Properties przelewy24Properties;
    private final Przelewy24RequestBodyMapper przelewy24RequestBodyMapper;
    private final PaymentUrlCreator paymentUrlCreator;
    private final Duration requestTimeout;

    public DefaultPrzelewy24ApiApiClient(
            HttpClient httpClient,
            Przelewy24Properties przelewy24Properties,
            ObjectMapper objectMapper
    ) {
        this(httpClient, przelewy24Properties, objectMapper, DEFAULT_REQUEST_TIMEOUT);
    }

    public DefaultPrzelewy24ApiApiClient(
            HttpClient httpClient,
            Przelewy24Properties przelewy24Properties,
            ObjectMapper objectMapper,
            Duration requestTimeout
    ) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.przelewy24Properties = przelewy24Properties;
        this.requestTimeout = requestTimeout;
        this.przelewy24RequestBodyMapper = new Przelewy24RequestBodyMapper(new Przelewy24CheckSumCalculator(
                przelewy24Properties.getMerchantDetails().getMerchantId(),
                przelewy24Properties.getMerchantDetails().getPosId(),
                przelewy24Properties.getCrc()
        ));
        this.paymentUrlCreator = new Przelewy24PaymentUrlCreator(przelewy24Properties);
        warnWhenApiUrlIsNotHttps(przelewy24Properties.getPayment24Url());
    }

    @Override
    public PaymentToken registryNewTransfer(RegistryTransferData registryTransferData) {
        Przelewy24ReqistryTransactionBody requestBody = przelewy24RequestBodyMapper.prepareRegistryTransaction(registryTransferData, przelewy24Properties);
        return registerTransaction("transaction registration", API_REGISTRY_ENDPOINT, requestBody);
    }

    @Override
    public PaymentToken registryNewSplitPaymentTransfer(SplitPaymentTransferData splitPaymentTransferData) {
        Przelewy24ReqistryTransactionBody requestBody = przelewy24RequestBodyMapper.prepareSplitPaymentTransaction(splitPaymentTransferData, przelewy24Properties);
        return registerTransaction("split payment registration", API_SPLIT_PAYMENT_REGISTRY_ENDPOINT, requestBody);
    }

    @Override
    public OfflineTransferDetails registryOfflineTransfer(TransactionToken transactionToken) {
        String operation = "offline transaction registration";
        HttpResponse<String> response = send(operation, post(API_OFFLINE_REGISTRY_ENDPOINT, new Przelewy24TokenBody(transactionToken.getValue())));
        requireSuccess(operation, response);
        OfflineTransferData data = read(response, OfflineTransferResponse.class).data();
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
        Przelewy24VerifyPaymentBody requestBody = przelewy24RequestBodyMapper.preparePaymentVerificationBody(verificationData, przelewy24Properties);
        HttpResponse<String> response = send(operation, put(API_VERIFY_ENDPOINT, requestBody));

        if (isNotSuccessful(response)) {
            log.atWarn().log("Payment verification rejected by Przelewy24 with HTTP {}", response.statusCode());
            return PaymentVerificationStatus.FAILURE;
        }
        PaymentVerificationResponse verificationResponse = read(response, PaymentVerificationResponse.class);
        if (verificationResponse.isSuccess()) {
            return PaymentVerificationStatus.SUCCESS;
        }
        return PaymentVerificationStatus.FAILURE;
    }

    @Override
    public PaymentRefundStatus refundPayment(RefundPaymentData verificationData) {
        String operation = "refund";
        Przelewy24RefundPaymentBody requestBody = przelewy24RequestBodyMapper.prepareRefundVerificationBody(verificationData, przelewy24Properties);
        HttpResponse<String> response = send(operation, post(API_REFUND_ENDPOINT, requestBody));

        if (response.statusCode() == 201) {
            PaymentRefundResponse paymentRefundResponse = read(response, PaymentRefundResponse.class);
            boolean isSuccess = paymentRefundResponse.data().stream()
                    .allMatch(PaymentRefundDataResponse::status);
            if (isSuccess) {
                return PaymentRefundStatus.success();
            }
            return PaymentRefundStatus.fail(paymentRefundResponse.data().stream()
                    .map(PaymentRefundDataResponse::message)
                    .collect(Collectors.joining(", ")));
        }

        if (response.statusCode() == 409) {
            PaymentRefundErrorResponse paymentRefundErrorResponse = read(response, PaymentRefundErrorResponse.class);
            String reason = paymentRefundErrorResponse.error().stream()
                    .map(PaymentRefundDataResponse::message)
                    .collect(Collectors.joining(","));
            log.atError().log("Refund rejected by Przelewy24 with HTTP 409: {}", reason);
            return PaymentRefundStatus.fail(reason);
        }
        log.atError().log("Refund failed with HTTP {}: {}", response.statusCode(), extractErrorMessage(response));
        return PaymentRefundStatus.fail("Refund failed. Check logs");
    }

    @Override
    public boolean hasApiAccess() {
        String operation = "access test";
        HttpResponse<String> response = send(operation, get(API_TEST_ACCESS_ENDPOINT));
        if (response.statusCode() == 401) {
            return false;
        }
        requireSuccess(operation, response);
        return Boolean.TRUE.equals(read(response, TestAccessResponse.class).data());
    }

    @Override
    public List<PaymentMethodInfo> getPaymentMethods(PaymentMethodsQuery query) {
        String operation = "payment methods lookup";
        StringJoiner parameters = new StringJoiner("&", "?", "").setEmptyValue("");
        query.getAmount().ifPresent(amount -> parameters.add("amount=" + Przelewy24AmountConverter.toPositiveMinorUnits(amount)));
        query.getCurrency().ifPresent(currency -> parameters.add("currency=" + encode(currency)));

        HttpResponse<String> response = send(operation, get(API_PAYMENT_METHODS_ENDPOINT + query.getLanguage().code() + parameters));
        if (response.statusCode() == 404) {
            return List.of();
        }
        requireSuccess(operation, response);
        return read(response, PaymentMethodsResponse.class).data().stream()
                .map(PaymentMethodData::toPaymentMethodInfo)
                .toList();
    }

    @Override
    public Optional<TransactionDetails> findTransaction(PaymentPurchaseId purchaseId) {
        String operation = "transaction lookup";
        HttpResponse<String> response = send(operation, get(API_TRANSACTION_BY_SESSION_ID_ENDPOINT + encode(purchaseId.getValue())));
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        requireSuccess(operation, response);
        return Optional.of(read(response, TransactionResponse.class).data().toTransactionDetails());
    }

    @Override
    public Optional<RefundDetails> findRefunds(OrderId orderId) {
        String operation = "refund lookup";
        HttpResponse<String> response = send(operation, get(API_REFUND_BY_ORDER_ID_ENDPOINT + orderId.getValue()));
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        requireSuccess(operation, response);
        return Optional.of(read(response, RefundDetailsResponse.class).data().toRefundDetails());
    }

    @Override
    public Optional<CardInfo> findCardInfo(OrderId orderId) {
        String operation = "card info lookup";
        HttpResponse<String> response = send(operation, get(API_CARD_INFO_ENDPOINT + orderId.getValue()));
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        requireSuccess(operation, response);
        return Optional.of(read(response, CardInfoResponse.class).data());
    }

    @Override
    public CardChargeResult chargeCard(TransactionToken transactionToken) {
        return chargeCard("card charge", post(API_CARD_CHARGE_ENDPOINT, new Przelewy24TokenBody(transactionToken.getValue())));
    }

    @Override
    public CardChargeResult chargeCardWith3ds(TransactionToken transactionToken) {
        return chargeCard("card charge with 3DS", post(API_CARD_CHARGE_WITH_3DS_ENDPOINT, new Przelewy24TokenBody(transactionToken.getValue())));
    }

    @Override
    public CardChargeResult payByCard(CardPaymentData cardPaymentData) {
        return chargeCard("card payment", post(API_CARD_PAY_ENDPOINT, przelewy24RequestBodyMapper.prepareCardPayBody(cardPaymentData)));
    }

    @Override
    public BlikChargeResult chargeBlikByCode(BlikCodeChargeData blikCodeChargeData) {
        return chargeBlik("BLIK charge by code", post(API_BLIK_CHARGE_BY_CODE_ENDPOINT, przelewy24RequestBodyMapper.prepareBlikChargeByCodeBody(blikCodeChargeData)));
    }

    @Override
    public BlikChargeResult chargeBlikByAlias(BlikAliasChargeData blikAliasChargeData) {
        return chargeBlik("BLIK charge by alias", post(API_BLIK_CHARGE_BY_ALIAS_ENDPOINT, przelewy24RequestBodyMapper.prepareBlikChargeByAliasBody(blikAliasChargeData)));
    }

    @Override
    public List<BlikAliasInfo> getBlikAliasesByEmail(String email) {
        return getBlikAliases(API_BLIK_ALIASES_BY_EMAIL_ENDPOINT + encode(requireEmail(email)));
    }

    @Override
    public List<BlikAliasInfo> getCustomBlikAliasesByEmail(String email) {
        return getBlikAliases(API_BLIK_ALIASES_BY_EMAIL_ENDPOINT + encode(requireEmail(email)) + "/custom");
    }

    @Override
    public TransactionHistoryPage getTransactionHistory(TransactionHistoryQuery query) {
        StringJoiner parameters = new StringJoiner("&", "?", "");
        parameters.add("dateFrom=" + query.getDateFrom().format(REPORT_DATE_FORMAT));
        parameters.add("dateTo=" + query.getDateTo().format(REPORT_DATE_FORMAT));
        query.getType().ifPresent(type -> parameters.add("type=" + type.code()));
        return getTransactionHistoryPage(API_REPORT_HISTORY_ENDPOINT + parameters);
    }

    @Override
    public TransactionHistoryPage getTransactionHistory(ReportPageToken nextPageToken) {
        return getTransactionHistoryPage(API_REPORT_HISTORY_ENDPOINT + "/" + encode(nextPageToken.getValue()));
    }

    @Override
    public BatchDetailsPage getBatchDetails(BatchId batchId) {
        return getBatchDetailsPage(API_REPORT_BATCH_DETAILS_ENDPOINT + "?batch=" + batchId.getValue());
    }

    @Override
    public BatchDetailsPage getBatchDetails(ReportPageToken nextPageToken) {
        return getBatchDetailsPage(API_REPORT_BATCH_DETAILS_ENDPOINT + "/" + encode(nextPageToken.getValue()));
    }

    private PaymentToken registerTransaction(String operation, String path, Przelewy24ReqistryTransactionBody requestBody) {
        HttpResponse<String> response = send(operation, post(path, requestBody));
        requireSuccess(operation, response);
        String token = read(response, Przelewy24RegistryTransactionResponse.class).getTokenValue();
        return new PaymentToken(token, paymentUrlCreator.createPaymentUrl(token));
    }

    private CardChargeResult chargeCard(String operation, HttpRequest request) {
        HttpResponse<String> response = send(operation, request);
        requireSuccess(operation, response);
        CardChargeData data = read(response, CardChargeResponse.class).data();
        if (response.statusCode() == 201 && data.redirectUrl() != null) {
            return CardChargeResult.requires3ds(OrderId.of(orZero(data.orderId())), data.redirectUrl());
        }
        return CardChargeResult.completed(OrderId.of(orZero(data.orderId())));
    }

    private BlikChargeResult chargeBlik(String operation, HttpRequest request) {
        HttpResponse<String> response = send(operation, request);
        requireSuccess(operation, response);
        BlikChargeData data = read(response, BlikChargeResponse.class).data();
        return new BlikChargeResult(OrderId.of(orZero(data.orderId())), data.message());
    }

    private List<BlikAliasInfo> getBlikAliases(String path) {
        String operation = "BLIK aliases lookup";
        HttpResponse<String> response = send(operation, get(path));
        if (response.statusCode() == 404) {
            return List.of();
        }
        requireSuccess(operation, response);
        return read(response, BlikAliasesResponse.class).data();
    }

    private TransactionHistoryPage getTransactionHistoryPage(String path) {
        String operation = "transaction history report";
        HttpResponse<String> response = send(operation, get(path));
        requireSuccess(operation, response);
        TransactionHistoryResponse history = read(response, TransactionHistoryResponse.class);
        return new TransactionHistoryPage(
                orEmpty(history.data()).stream().map(ReportSummaryData::toReportSummary).toList(),
                orEmpty(history.pageInformation()),
                toPageToken(history.token())
        );
    }

    private BatchDetailsPage getBatchDetailsPage(String path) {
        String operation = "batch details report";
        HttpResponse<String> response = send(operation, get(path));
        requireSuccess(operation, response);
        BatchDetailsResponse details = read(response, BatchDetailsResponse.class);
        return new BatchDetailsPage(
                orEmpty(details.data()).stream().map(BatchDetailsData::toBatchDetails).toList(),
                details.pageInformation(),
                toPageToken(details.token())
        );
    }

    private HttpRequest get(String path) {
        return baseRequest(path).GET().build();
    }

    private HttpRequest post(String path, Object body) {
        return baseRequest(path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();
    }

    private HttpRequest put(String path, Object body) {
        return baseRequest(path)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build();
    }

    private HttpRequest.Builder baseRequest(String path) {
        return HttpRequest.newBuilder()
                .uri(URI.create(przelewy24Properties.getPayment24Url() + path))
                .timeout(requestTimeout)
                .header("Authorization", "Basic " + prepareAuth());
    }

    private HttpResponse<String> send(String operation, HttpRequest request) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw Przelewy24ApiException.communicationFailure(operation, e);
        } catch (IOException e) {
            throw Przelewy24ApiException.communicationFailure(operation, e);
        }
    }

    private void requireSuccess(String operation, HttpResponse<String> response) {
        if (isNotSuccessful(response)) {
            throw Przelewy24ApiException.unexpectedStatus(operation, response.statusCode(), extractErrorMessage(response));
        }
    }

    private static boolean isNotSuccessful(HttpResponse<String> response) {
        return response.statusCode() < 200 || response.statusCode() >= 300;
    }

    private <T> T read(HttpResponse<String> response, Class<T> type) {
        return objectMapper.readValue(response.body(), type);
    }

    private String extractErrorMessage(HttpResponse<String> response) {
        try {
            Map<?, ?> body = objectMapper.readValue(response.body(), Map.class);
            Object error = body.get("error");
            if (error == null) {
                return null;
            }
            String message = String.valueOf(error);
            return message.length() > MAX_ERROR_MESSAGE_LENGTH ? message.substring(0, MAX_ERROR_MESSAGE_LENGTH) : message;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private String prepareAuth() {
        String auth = przelewy24Properties.getMerchantDetails().getMerchantId().getValue() + ":" + przelewy24Properties.getReportsKey();
        return Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
    }

    private static String requireEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        return email;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static ReportPageToken toPageToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        return ReportPageToken.of(token);
    }

    private static <T> List<T> orEmpty(List<T> list) {
        return list == null ? List.of() : list;
    }

    private static BigDecimal toMajorUnits(Long minorUnits) {
        return minorUnits == null ? null : BigDecimal.valueOf(minorUnits, 2);
    }

    private static long orZero(Long value) {
        return value == null ? 0L : value;
    }

    private static int orZero(Integer value) {
        return value == null ? 0 : value;
    }

    private static void warnWhenApiUrlIsNotHttps(String apiUrl) {
        if (apiUrl == null || !apiUrl.startsWith("https://")) {
            log.atWarn().log("Przelewy24 API URL does not use HTTPS, credentials will be sent unencrypted: {}", apiUrl);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Przelewy24RegistryTransactionResponse(Przelewy24Token data, Integer responseCode) {

        String getTokenValue() {
            return data.token();
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Przelewy24Token(String token) {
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
    private record PaymentMethodsResponse(List<PaymentMethodData> data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PaymentMethodData(Integer id, String name, String group, String subgroup, Boolean status, String imgUrl,
                                     String mobileImgUrl, Boolean mobile, PaymentMethodInfo.AvailabilityHours availabilityHours) {

        PaymentMethodInfo toPaymentMethodInfo() {
            return new PaymentMethodInfo(orZero(id), name, group, subgroup, Boolean.TRUE.equals(status), imgUrl, mobileImgUrl,
                    Boolean.TRUE.equals(mobile), availabilityHours);
        }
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
            return new TransactionDetails(OrderId.of(orZero(orderId)), sessionId, TransactionStatus.of(orZero(status)), toMajorUnits(amount),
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

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record CardInfoResponse(CardInfo data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record CardChargeResponse(CardChargeData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record CardChargeData(Long orderId, String redirectUrl) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BlikChargeResponse(BlikChargeData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BlikChargeData(Long orderId, String message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BlikAliasesResponse(List<BlikAliasInfo> data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TransactionHistoryResponse(List<ReportSummaryData> data, String token, List<ReportPageInformation> pageInformation) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BatchDetailsResponse(List<BatchDetailsData> data, String token, ReportPageInformation pageInformation) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BatchDetailsData(ReportSummaryData overall, List<Map<String, Object>> transactions, List<Map<String, Object>> refunds) {

        BatchDetailsPage.BatchDetails toBatchDetails() {
            return new BatchDetailsPage.BatchDetails(
                    overall == null ? null : overall.toReportSummary(),
                    orEmpty(transactions),
                    orEmpty(refunds)
            );
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ReportSummaryData(String type, Long amount, String currency, List<ReportSummaryDetailData> details) {

        ReportSummary toReportSummary() {
            return new ReportSummary(type, toMajorUnits(amount), currency,
                    orEmpty(details).stream().map(ReportSummaryDetailData::toDetail).toList());
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ReportSummaryDetailData(String dateIn, String dateOut, Long batchId, Long commision, Long charge, Long refund) {

        ReportSummary.Detail toDetail() {
            return new ReportSummary.Detail(dateIn, dateOut, orZero(batchId), toMajorUnits(commision), toMajorUnits(charge), toMajorUnits(refund));
        }
    }
}

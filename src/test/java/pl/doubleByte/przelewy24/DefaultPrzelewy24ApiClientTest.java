package pl.doubleByte.przelewy24;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.facade.*;
import pl.doubleByte.przelewy24.models.PaymentPurchaseId;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import org.assertj.core.api.InstanceOfAssertFactories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DefaultPrzelewy24ApiClientTest {

    private static final WireMockServer SERVER = new WireMockServer(options().dynamicPort());
    private static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder().build();

    private final Przelewy24ApiStubber stubber = new Przelewy24ApiStubber(SERVER);
    private Przelewy24ApiClient client;

    @BeforeAll
    static void startServer() {
        SERVER.start();
    }

    @AfterAll
    static void stopServer() {
        SERVER.stop();
    }

    @BeforeEach
    void setUp() {
        SERVER.resetAll();
        client = new DefaultPrzelewy24ApiApiClient(
                HttpClient.newHttpClient(),
                SamplePrzelewy24Properties.withApiUrl(SERVER.baseUrl()),
                OBJECT_MAPPER
        );
    }

    @Test
    void shouldRegisterTransactionWithAmountInMinorUnitsAndValidSign() {
        // given
        stubber.shouldRegisterTransaction("TOKEN-123");

        // when
        PaymentToken token = client.registryNewTransfer(SampleRequests.registryTransfer());

        // then
        assertThat(token.getToken()).isEqualTo("TOKEN-123");
        assertThat(token.getRedirectUrl()).isEqualTo(SERVER.baseUrl() + "/trnRequest/TOKEN-123");
        Map<String, Object> body = bodyOf(stubber.lastRequestTo("/api/v1/transaction/register"));
        assertThat(body)
                .containsEntry("merchantId", "11111")
                .containsEntry("posId", "22222")
                .containsEntry("sessionId", "session-1")
                .containsEntry("amount", "1234")
                .containsEntry("currency", "PLN")
                .containsEntry("urlReturn", SamplePrzelewy24Properties.RETURN_URL + "?purchaseId=session-1")
                .containsEntry("urlStatus", SamplePrzelewy24Properties.STATUS_URL)
                .containsEntry("sign", "1d4b36670a57e0235a2331f837b8fd0dca9985ef42e77c923709e0cb1192e06b58d97e7cb823d2a78b7be852817d2b84")
                .doesNotContainKey("splitPaymentDetails");
    }

    @Test
    void shouldSendBasicAuthorizationWithMerchantIdAndReportsKey() {
        // given
        stubber.shouldRegisterTransaction("TOKEN-123");

        // when
        client.registryNewTransfer(SampleRequests.registryTransfer());

        // then
        assertThat(stubber.lastRequestTo("/api/v1/transaction/register").getHeader("Authorization"))
                .isEqualTo(Przelewy24ApiStubber.EXPECTED_AUTHORIZATION);
    }

    @Test
    void shouldSendShippingCostInMinorUnits() {
        // given
        stubber.shouldRegisterTransaction("TOKEN-123");

        // when
        client.registryNewTransfer(SampleRequests.registryTransferWithShipping(new BigDecimal("15.00")));

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/transaction/register"))).containsEntry("shipping", 1500);
    }

    @Test
    void shouldNotSendTransactionWhenPriceHasMoreThanTwoDecimalPlaces() {
        // when & then
        assertThatThrownBy(() -> client.registryNewTransfer(SampleRequests.registryTransfer(new BigDecimal("12.345"))))
                .isInstanceOf(Przelewy24InvalidAmountException.class);
        assertThat(stubber.allRequests()).isEmpty();
    }

    @Test
    void shouldThrowApiExceptionWithoutResponseBodyWhenRegistrationIsRejected() {
        // given
        stubber.shouldRejectTransactionRegistration();

        // when & then
        assertThatThrownBy(() -> client.registryNewTransfer(SampleRequests.registryTransfer()))
                .isInstanceOf(Przelewy24ApiException.class)
                .hasMessageContaining("HTTP 400")
                .hasMessageContaining("Incorrect sign")
                .satisfies(exception -> assertThat(((Przelewy24ApiException) exception).getStatusCode()).isEqualTo(400));
    }

    @Test
    void shouldRegisterSplitPaymentTransaction() {
        // given
        stubber.shouldRegisterSplitPaymentTransaction("SPLIT-TOKEN");

        // when
        PaymentToken token = client.registryNewSplitPaymentTransfer(SampleRequests.splitPaymentTransfer());

        // then
        assertThat(token.getToken()).isEqualTo("SPLIT-TOKEN");
        Map<String, Object> body = bodyOf(stubber.lastRequestTo("/api/v1/transaction/register/splitpayment"));
        assertThat(body).containsEntry("amount", "1234");
        assertThat(body.get("splitPaymentDetails")).isEqualTo(Map.of(
                "vatAmount", 231,
                "invoiceNumber", "FV/1/2026",
                "nip", "5260250995",
                "iban", "PL61109010140000071219812874"));
    }

    @Test
    void shouldRegisterOfflineTransaction() {
        // given
        stubber.shouldRegisterOfflineTransaction();

        // when
        OfflineTransferDetails details = client.registryOfflineTransfer(TransactionToken.of(SampleRequests.TOKEN));

        // then
        assertThat(details.orderId()).isEqualTo(OrderId.of(SampleRequests.ORDER_ID));
        assertThat(details.amount()).isEqualByComparingTo("12.34");
        assertThat(details.iban()).isEqualTo("PL61109010140000071219812874");
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/transaction/registerOffline"))).containsEntry("token", SampleRequests.TOKEN);
    }

    @Test
    void shouldVerifyPaymentWithValidSign() {
        // given
        stubber.shouldVerifyPayment();

        // when
        PaymentVerificationStatus status = client.verifyPayment(SampleRequests.verification());

        // then
        assertThat(status).isEqualTo(PaymentVerificationStatus.SUCCESS);
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/transaction/verify")))
                .containsEntry("amount", 1234)
                .containsEntry("orderId", 987654321)
                .containsEntry("sign", "80d44ecdc95496bfabe7dabc9949a0128698a64cd6af468053986d53ea6860f60ef16714663b733ca41e7ee1d4a3fd1b");
    }

    @Test
    void shouldReturnFailureWhenVerificationIsRejected() {
        // given
        stubber.shouldRejectPaymentVerification();

        // when
        PaymentVerificationStatus status = client.verifyPayment(SampleRequests.verification());

        // then
        assertThat(status).isEqualTo(PaymentVerificationStatus.FAILURE);
    }

    @Test
    void shouldReturnFailureWhenVerificationResponseHasNoStatus() {
        // given
        stubber.shouldReturnVerificationWithoutStatus();

        // when
        PaymentVerificationStatus status = client.verifyPayment(SampleRequests.verification());

        // then
        assertThat(status).isEqualTo(PaymentVerificationStatus.FAILURE);
    }

    @Test
    void shouldRefundPayment() {
        // given
        stubber.shouldRefundPayment();

        // when
        PaymentRefundStatus status = client.refundPayment(SampleRequests.refund());

        // then
        assertThat(status.isFailed()).isFalse();
        Map<String, Object> body = bodyOf(stubber.lastRequestTo("/api/v1/transaction/refund"));
        assertThat(body).containsEntry("urlStatus", SamplePrzelewy24Properties.REFUND_STATUS_URL);
        assertThat(body.get("refunds")).asInstanceOf(InstanceOfAssertFactories.LIST).singleElement()
                .satisfies(refund -> assertThat(asMap(refund)).containsEntry("amount", 500));
    }

    @Test
    void shouldReturnFailedRefundWithReasonOnConflict() {
        // given
        stubber.shouldRejectRefundWithConflict();

        // when
        PaymentRefundStatus status = client.refundPayment(SampleRequests.refund());

        // then
        assertThat(status.isFailed()).isTrue();
        assertThat(status.getMessage()).isEqualTo("Insufficient funds");
    }

    @Test
    void shouldConfirmApiAccess() {
        // given
        stubber.shouldGrantApiAccess();

        // when & then
        assertThat(client.hasApiAccess()).isTrue();
    }

    @Test
    void shouldReportMissingApiAccess() {
        // given
        stubber.shouldDenyApiAccess();

        // when & then
        assertThat(client.hasApiAccess()).isFalse();
    }

    @Test
    void shouldReturnPaymentMethodsForAmountInMinorUnits() {
        // given
        stubber.shouldReturnPaymentMethods();

        // when
        List<PaymentMethodInfo> methods = client.getPaymentMethods(PaymentMethodsQuery.builder()
                .language(PaymentMethodsLanguage.PL)
                .amount(new BigDecimal("1.50"))
                .currency("PLN")
                .build());

        // then
        assertThat(methods).singleElement().satisfies(method -> {
            assertThat(method.id()).isEqualTo(154);
            assertThat(method.name()).isEqualTo("BLIK");
            assertThat(method.active()).isTrue();
            assertThat(method.availabilityHours().saturday()).isEqualTo("00-24");
        });
        assertThat(stubber.lastRequestTo("/api/v1/payment/methods/pl?amount=150&currency=PLN")).isNotNull();
    }

    @Test
    void shouldFindTransactionBySessionId() {
        // given
        stubber.shouldReturnTransaction();

        // when
        Optional<TransactionDetails> transaction = client.findTransaction(PaymentPurchaseId.of(SampleRequests.SESSION_ID));

        // then
        assertThat(transaction).hasValueSatisfying(details -> {
            assertThat(details.orderId()).isEqualTo(OrderId.of(SampleRequests.ORDER_ID));
            assertThat(details.status()).isEqualTo(TransactionStatus.PAYMENT_MADE);
            assertThat(details.amount()).isEqualByComparingTo("12.34");
            assertThat(details.clientEmail()).isEqualTo("jan@example.com");
        });
    }

    @Test
    void shouldReturnEmptyWhenTransactionDoesNotExist() {
        // given
        stubber.shouldNotFindTransaction();

        // when
        Optional<TransactionDetails> transaction = client.findTransaction(PaymentPurchaseId.of(SampleRequests.SESSION_ID));

        // then
        assertThat(transaction).isEmpty();
    }

    @Test
    void shouldEncodeSessionIdInPath() {
        // given
        stubber.shouldNotFindTransaction();

        // when
        client.findTransaction(PaymentPurchaseId.of("a/b c"));

        // then
        assertThat(stubber.lastRequestTo("/api/v1/transaction/by/sessionId/a%2Fb%20c")).isNotNull();
    }

    @Test
    void shouldFindRefundsByOrderId() {
        // given
        stubber.shouldReturnRefunds();

        // when
        Optional<RefundDetails> refunds = client.findRefunds(OrderId.of(SampleRequests.ORDER_ID));

        // then
        assertThat(refunds).hasValueSatisfying(details -> {
            assertThat(details.amount()).isEqualByComparingTo("12.34");
            assertThat(details.refunds()).singleElement().satisfies(refund -> {
                assertThat(refund.requestId()).isEqualTo("request-1");
                assertThat(refund.amount()).isEqualByComparingTo("5.00");
            });
        });
    }

    @Test
    void shouldReturnEmptyWhenRefundsDoNotExist() {
        // given
        stubber.shouldNotFindRefunds();

        // when & then
        assertThat(client.findRefunds(OrderId.of(SampleRequests.ORDER_ID))).isEmpty();
    }

    @Test
    void shouldFindCardInfo() {
        // given
        stubber.shouldReturnCardInfo();

        // when
        Optional<CardInfo> cardInfo = client.findCardInfo(OrderId.of(SampleRequests.ORDER_ID));

        // then
        assertThat(cardInfo).hasValueSatisfying(info -> {
            assertThat(info.refId()).isEqualTo("ref-1");
            assertThat(info.mask()).isEqualTo("xxxx-1111");
        });
    }

    @Test
    void shouldChargeCardWithoutRedirect() {
        // given
        stubber.shouldChargeCard();

        // when
        CardChargeResult result = client.chargeCard(TransactionToken.of(SampleRequests.TOKEN));

        // then
        assertThat(result.orderId()).isEqualTo(OrderId.of(SampleRequests.ORDER_ID));
        assertThat(result.isRedirectTo3dsRequired()).isFalse();
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/card/charge"))).containsEntry("token", SampleRequests.TOKEN);
    }

    @Test
    void shouldReturnRedirectWhenCardChargeRequires3ds() {
        // given
        stubber.shouldRequire3dsForCardCharge();

        // when
        CardChargeResult result = client.chargeCardWith3ds(TransactionToken.of(SampleRequests.TOKEN));

        // then
        assertThat(result.isRedirectTo3dsRequired()).isTrue();
        assertThat(result.getRedirectUrl()).contains("https://3ds.example.com");
    }

    @Test
    void shouldPayByCardWithExpiryDateInMonthYearFormat() {
        // given
        stubber.shouldPayByCard();

        // when
        CardChargeResult result = client.payByCard(SampleRequests.cardPayment("4111111111111111", "737"));

        // then
        assertThat(result.orderId()).isEqualTo(OrderId.of(SampleRequests.ORDER_ID));
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/card/pay")))
                .containsEntry("transactionToken", SampleRequests.TOKEN)
                .containsEntry("cardNumber", "4111111111111111")
                .containsEntry("cardDate", "122030")
                .containsEntry("cvv", "737")
                .containsEntry("clientName", "Jan Kowalski");
    }

    @Test
    void shouldChargeBlikByCodeWithoutOptionalFields() {
        // given
        stubber.shouldChargeBlikByCode();

        // when
        BlikChargeResult result = client.chargeBlikByCode(BlikCodeChargeData.builder()
                .token(TransactionToken.of(SampleRequests.TOKEN))
                .blikCode("777123")
                .build());

        // then
        assertThat(result.orderId()).isEqualTo(OrderId.of(SampleRequests.ORDER_ID));
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/paymentMethod/blik/chargeByCode")))
                .containsOnlyKeys("token", "blikCode")
                .containsEntry("blikCode", "777123");
    }

    @Test
    void shouldChargeBlikByCodeRegisteringRecurringAlias() {
        // given
        stubber.shouldChargeBlikByCode();

        // when
        client.chargeBlikByCode(BlikCodeChargeData.builder()
                .token(TransactionToken.of(SampleRequests.TOKEN))
                .blikCode("777123")
                .alias(BlikAlias.of("alias-1", "Moje konto"))
                .recurring(BlikRecurring.builder()
                        .type("M")
                        .expirationDate(OffsetDateTime.of(2027, 12, 31, 0, 0, 0, 0, ZoneOffset.UTC))
                        .limitAmount(new BigDecimal("100.00"))
                        .build())
                .build());

        // then
        Map<String, Object> body = bodyOf(stubber.lastRequestTo("/api/v1/paymentMethod/blik/chargeByCode"));
        assertThat(body)
                .containsEntry("aliasValue", "alias-1")
                .containsEntry("aliasLabel", "Moje konto");
        assertThat(asMap(body.get("recurring")))
                .containsEntry("type", "M")
                .containsEntry("expirationDate", "2027-12-31T00:00:00Z")
                .containsEntry("limitAmount", 10000)
                .doesNotContainKey("frequency");
    }

    @Test
    void shouldChargeBlikByAlias() {
        // given
        stubber.shouldChargeBlikByAlias();

        // when
        client.chargeBlikByAlias(BlikAliasChargeData.builder()
                .token(TransactionToken.of(SampleRequests.TOKEN))
                .byAlias()
                .build());

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/paymentMethod/blik/chargeByAlias")))
                .containsOnlyKeys("token", "type")
                .containsEntry("type", "alias");
    }

    @Test
    void shouldChargeBlikByAlternativeKey() {
        // given
        stubber.shouldChargeBlikByAlias();

        // when
        client.chargeBlikByAlias(BlikAliasChargeData.builder()
                .token(TransactionToken.of(SampleRequests.TOKEN))
                .byAlternativeKey("key-2")
                .build());

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/paymentMethod/blik/chargeByAlias")))
                .containsEntry("type", "alternativeKey")
                .containsEntry("alternativeKey", "key-2");
    }

    @Test
    void shouldThrowApiExceptionWhenBlikAliasIsAmbiguous() {
        // given
        stubber.shouldRejectAmbiguousBlikAlias();

        // when & then
        assertThatThrownBy(() -> client.chargeBlikByAlias(BlikAliasChargeData.builder()
                .token(TransactionToken.of(SampleRequests.TOKEN))
                .byAlias()
                .build()))
                .isInstanceOf(Przelewy24ApiException.class)
                .hasMessageContaining("HTTP 409");
    }

    @Test
    void shouldReturnBlikAliasesByEmail() {
        // given
        stubber.shouldReturnBlikAliases("/api/v1/paymentMethod/blik/getAliasesByEmail/jan%40example.com");

        // when
        List<BlikAliasInfo> aliases = client.getBlikAliasesByEmail("jan@example.com");

        // then
        assertThat(aliases).singleElement().satisfies(alias -> {
            assertThat(alias.value()).isEqualTo("alias-1");
            assertThat(alias.status()).isEqualTo("REGISTERED");
        });
    }

    @Test
    void shouldReturnCustomBlikAliasesByEmail() {
        // given
        stubber.shouldReturnBlikAliases("/api/v1/paymentMethod/blik/getAliasesByEmail/jan%40example.com/custom");

        // when
        List<BlikAliasInfo> aliases = client.getCustomBlikAliasesByEmail("jan@example.com");

        // then
        assertThat(aliases).hasSize(1);
    }

    @Test
    void shouldReturnNoBlikAliasesWhenNoneExist() {
        // given
        stubber.shouldNotFindBlikAliases();

        // when & then
        assertThat(client.getBlikAliasesByEmail("jan@example.com")).isEmpty();
    }

    @Test
    void shouldReturnTransactionHistoryWithNextPageToken() {
        // given
        stubber.shouldReturnTransactionHistory();

        // when
        TransactionHistoryPage page = client.getTransactionHistory(TransactionHistoryQuery.builder()
                .dateFrom(LocalDate.of(2026, 12, 1))
                .dateTo(LocalDate.of(2026, 12, 12))
                .type(ReportObjectType.TRANSACTION)
                .build());

        // then
        assertThat(page.getNextPageToken()).contains(ReportPageToken.of("next-page"));
        assertThat(page.summaries()).singleElement().satisfies(summary -> {
            assertThat(summary.amount()).isEqualByComparingTo("12.34");
            assertThat(summary.details()).singleElement()
                    .satisfies(detail -> assertThat(detail.commission()).isEqualByComparingTo("0.25"));
        });
        assertThat(stubber.lastRequestTo("/api/v1/report/history?dateFrom=20261201&dateTo=20261212&type=transaction")).isNotNull();
    }

    @Test
    void shouldReturnLastTransactionHistoryPageWithoutNextToken() {
        // given
        stubber.shouldReturnLastTransactionHistoryPage();

        // when
        TransactionHistoryPage page = client.getTransactionHistory(ReportPageToken.of("next-page"));

        // then
        assertThat(page.getNextPageToken()).isEmpty();
        assertThat(page.summaries()).isEmpty();
    }

    @Test
    void shouldReturnBatchDetails() {
        // given
        stubber.shouldReturnBatchDetails();

        // when
        BatchDetailsPage page = client.getBatchDetails(BatchId.of(555));

        // then
        assertThat(page.getNextPageToken()).isEmpty();
        assertThat(page.batches()).singleElement().satisfies(batch -> {
            assertThat(batch.overall().amount()).isEqualByComparingTo("12.34");
            assertThat(batch.transactions()).hasSize(1);
        });
        assertThat(stubber.lastRequestTo("/api/v1/report/batch/details?batch=555")).isNotNull();
    }

    @Test
    void shouldThrowApiExceptionOnServerError() {
        // given
        stubber.shouldFailWithServerError("/api/v1/card/charge");

        // when & then
        assertThatThrownBy(() -> client.chargeCard(TransactionToken.of(SampleRequests.TOKEN)))
                .isInstanceOf(Przelewy24ApiException.class)
                .hasMessageContaining("HTTP 500");
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> bodyOf(LoggedRequest request) {
        return OBJECT_MAPPER.readValue(request.getBodyAsString(), Map.class);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object value) {
        return (Map<String, Object>) value;
    }
}

package pl.doubleByte.przelewy24;

import org.assertj.core.api.InstanceOfAssertFactories;
import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.facade.*;
import pl.doubleByte.przelewy24.models.AdditionalDetails;
import pl.doubleByte.przelewy24.models.PaymentMethod;
import pl.doubleByte.przelewy24.models.PaymentPurchaseId;
import tools.jackson.core.JacksonException;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Przelewy24TransactionApiTest extends Przelewy24ApiTestBase {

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
    void shouldSendBasicAuthorizationWithPosIdAndReportsKey() {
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
    void shouldThrowApiExceptionWhenVerificationIsNotAuthorized() {
        // given
        stubber.shouldDenyPaymentVerificationAccess();

        // when & then
        assertThatThrownBy(() -> client.verifyPayment(SampleRequests.verification()))
                .isInstanceOf(Przelewy24ApiException.class)
                .hasMessageContaining("HTTP 401")
                .hasMessageContaining("Check posId and the API key")
                .satisfies(exception -> assertThat(((Przelewy24ApiException) exception).getStatusCode()).isEqualTo(401));
    }

    @Test
    void shouldThrowApiExceptionWhenVerificationFailsWithServerError() {
        // given
        stubber.shouldFailWithServerError("/api/v1/transaction/verify");

        // when & then
        assertThatThrownBy(() -> client.verifyPayment(SampleRequests.verification()))
                .isInstanceOf(Przelewy24ApiException.class)
                .hasMessageContaining("HTTP 500");
    }

    @Test
    void shouldThrowApiExceptionWhenResponseCannotBeRead() {
        // given
        stubber.shouldReturnUnreadableRegistrationResponse();

        // when & then
        assertThatThrownBy(() -> client.registryNewTransfer(SampleRequests.registryTransfer()))
                .isInstanceOf(Przelewy24ApiException.class)
                .hasMessageContaining("transaction registration")
                .hasMessageNotContaining("maintenance")
                .hasCauseInstanceOf(JacksonException.class);
    }

    @Test
    void shouldThrowApiExceptionWhenRegistrationResponseHasNoData() {
        // given
        stubber.shouldReturnRegistrationWithoutData();

        // when & then
        assertThatThrownBy(() -> client.registryNewTransfer(SampleRequests.registryTransfer()))
                .isInstanceOf(Przelewy24ApiException.class)
                .hasMessageContaining("HTTP 200");
    }

    @Test
    void shouldThrowApiExceptionWhenTransactionResponseHasNoData() {
        // given
        stubber.shouldReturnTransactionWithoutData();

        // when & then
        assertThatThrownBy(() -> client.findTransaction(PaymentPurchaseId.of(SampleRequests.SESSION_ID)))
                .isInstanceOf(Przelewy24ApiException.class)
                .hasMessageContaining("transaction lookup");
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
    void shouldReturnFailedRefundWhenPrzelewy24ConfirmsNoRefunds() {
        // given
        stubber.shouldConfirmNoRefunds();

        // when
        PaymentRefundStatus status = client.refundPayment(SampleRequests.refund());

        // then
        assertThat(status.isFailed()).isTrue();
        assertThat(status.getMessage()).isEqualTo("Przelewy24 confirmed 0 of 1 requested refunds");
    }

    @Test
    void shouldReturnFailedRefundWhenConfirmationHasNoData() {
        // given
        stubber.shouldConfirmRefundWithoutData();

        // when
        PaymentRefundStatus status = client.refundPayment(SampleRequests.refund());

        // then
        assertThat(status.isFailed()).isTrue();
        assertThat(status.getMessage()).isEqualTo("Przelewy24 confirmed 0 of 1 requested refunds");
    }

    @Test
    void shouldReturnFailedRefundWithReasonWhenPrzelewy24RejectsIt() {
        // given
        stubber.shouldConfirmRejectedRefund();

        // when
        PaymentRefundStatus status = client.refundPayment(SampleRequests.refund());

        // then
        assertThat(status.isFailed()).isTrue();
        assertThat(status.getMessage()).isEqualTo("Amount too high");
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
    void shouldFindTransactionBySessionId() {
        // given
        stubber.shouldReturnTransaction();

        // when
        Optional<TransactionDetails> transaction = client.findTransaction(PaymentPurchaseId.of(SampleRequests.SESSION_ID));

        // then
        assertThat(transaction).hasValueSatisfying(details -> {
            assertThat(details.orderId()).isEqualTo(OrderId.of(SampleRequests.ORDER_ID));
            assertThat(details.status()).isEqualTo(TransactionStatus.PAYMENT_MADE);
            assertThat(details.statusCode()).isEqualTo(2);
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
    void shouldSendMethodRefIdAndTransferLabelOfTransaction() {
        // given
        stubber.shouldRegisterTransaction("TOKEN-123");

        // when
        client.registryNewTransfer(SampleRequests.registryTransfer(SampleRequests.paymentDetails()
                .method(PaymentMethod.BLIK)
                .methodRefId("alias-42")
                .transferLabel("Zamowienie 42")
                .build()));

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/transaction/register")))
                .containsEntry("methodRefId", "alias-42")
                .containsEntry("transferLabel", "Zamowienie 42")
                .containsEntry("method", 154);
    }

    @Test
    void shouldNotSendPaymentMethodWhenCustomerChoosesItOnPrzelewy24Page() {
        // given
        stubber.shouldRegisterTransaction("TOKEN-123");

        // when
        client.registryNewTransfer(SampleRequests.registryTransfer(SampleRequests.paymentDetails().withoutMethod().build()));

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/transaction/register"))).doesNotContainKey("method");
    }

    @Test
    void shouldSendCardPaymentNotificationUrlWhenConfigured() {
        // given
        stubber.shouldRegisterTransaction("TOKEN-123");
        Przelewy24ApiClient clientWithCardNotifications = Przelewy24ApiClientFactory.builder()
                .properties(SamplePrzelewy24Properties.withCardNotificationUrl(SERVER.baseUrl()))
                .build();

        // when
        clientWithCardNotifications.registryNewTransfer(SampleRequests.registryTransfer());

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/transaction/register")))
                .containsEntry("urlCardPaymentNotification", SamplePrzelewy24Properties.CARD_NOTIFICATION_URL);
    }

    @Test
    void shouldNotSendCardPaymentNotificationUrlWhenNotConfigured() {
        // given
        stubber.shouldRegisterTransaction("TOKEN-123");

        // when
        client.registryNewTransfer(SampleRequests.registryTransfer());

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/transaction/register"))).doesNotContainKey("urlCardPaymentNotification");
    }

    @Test
    void shouldNotSendFieldsMissingInSplitPaymentSchema() {
        // given
        stubber.shouldRegisterSplitPaymentTransaction("SPLIT-TOKEN");

        // when
        client.registryNewSplitPaymentTransfer(SampleRequests.splitPaymentTransfer());

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/transaction/register/splitpayment")))
                .doesNotContainKeys("waitForResult", "regulationAccept", "mobileLib", "additional");
    }

    @Test
    void shouldSendRefundsUuidWithinPrzelewy24LengthLimit() {
        // given
        stubber.shouldRefundPayment();

        // when
        client.refundPayment(SampleRequests.refund());

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/transaction/refund")))
                .containsEntry("refundsUuid", "00000000000000000000000000000002")
                .containsEntry("requestId", "00000000-0000-0000-0000-000000000001");
    }

    @Test
    void shouldSendPaymentMethodIdTakenFromPaymentMethodsList() {
        // given
        stubber.shouldRegisterTransaction("TOKEN-123");

        // when
        client.registryNewTransfer(SampleRequests.registryTransfer(SampleRequests.paymentDetails().methodId(303).build()));

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/transaction/register"))).containsEntry("method", 303);
    }

    @Test
    void shouldSendPsuWithoutShippingRequiredByBlik() {
        // given
        stubber.shouldRegisterTransaction("TOKEN-123");

        // when
        client.registryNewTransfer(SampleRequests.registryTransferWithAdditional(
                AdditionalDetails.ofPsu(new AdditionalDetails.PSU("203.0.113.10", "Mozilla/5.0"))));

        // then
        Map<String, Object> additional = asMap(bodyOf(stubber.lastRequestTo("/api/v1/transaction/register")).get("additional"));
        assertThat(additional).doesNotContainKey("shipping");
        assertThat(asMap(additional.get("PSU")))
                .containsEntry("IP", "203.0.113.10")
                .containsEntry("userAgent", "Mozilla/5.0");
    }
}

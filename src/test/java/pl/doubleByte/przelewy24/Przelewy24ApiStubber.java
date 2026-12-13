package pl.doubleByte.przelewy24;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.MappingBuilder;
import com.github.tomakehurst.wiremock.verification.LoggedRequest;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.any;
import static com.github.tomakehurst.wiremock.client.WireMock.anyRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.anyUrl;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.put;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;

class Przelewy24ApiStubber {

    static final String EXPECTED_AUTHORIZATION = "Basic MjIyMjI6cmVwb3J0cy1rZXk=";

    private final WireMockServer server;

    Przelewy24ApiStubber(WireMockServer server) {
        this.server = server;
    }

    void shouldRegisterTransaction(String token) {
        stub(post(urlEqualTo("/api/v1/transaction/register")), 200, "{\"data\":{\"token\":\"" + token + "\"},\"responseCode\":0}");
    }

    void shouldRejectTransactionRegistration() {
        stub(post(urlEqualTo("/api/v1/transaction/register")), 400, "{\"error\":\"Incorrect sign\",\"code\":400}");
    }

    void shouldRegisterSplitPaymentTransaction(String token) {
        stub(post(urlEqualTo("/api/v1/transaction/register/splitpayment")), 200, "{\"data\":{\"token\":\"" + token + "\"},\"responseCode\":0}");
    }

    void shouldRegisterOfflineTransaction() {
        stub(post(urlEqualTo("/api/v1/transaction/registerOffline")), 200, """
                {"data":{"orderId":987654321,"sessionId":"session-1","amount":1234,"statement":"p24-A1",
                "iban":"PL61109010140000071219812874","ibanOwner":"PayPro SA","ibanOwnerAddress":"Poznan"},"responseCode":0}
                """);
    }

    void shouldVerifyPayment() {
        stub(put(urlEqualTo("/api/v1/transaction/verify")), 200, "{\"data\":{\"status\":\"success\"},\"responseCode\":0}");
    }

    void shouldRejectPaymentVerification() {
        stub(put(urlEqualTo("/api/v1/transaction/verify")), 400, "{\"error\":\"Incorrect sign\",\"code\":400}");
    }

    void shouldDenyPaymentVerificationAccess() {
        stub(put(urlEqualTo("/api/v1/transaction/verify")), 401, "{\"error\":\"Incorrect authentication\",\"code\":401}");
    }

    void shouldReturnUnreadableRegistrationResponse() {
        stub(post(urlEqualTo("/api/v1/transaction/register")), 200, "<html>maintenance</html>");
    }

    void shouldReturnRegistrationWithoutData() {
        stub(post(urlEqualTo("/api/v1/transaction/register")), 200, "{\"responseCode\":0}");
    }

    void shouldReturnTransactionWithoutData() {
        stub(get(urlPathEqualTo("/api/v1/transaction/by/sessionId/session-1")), 200, "{\"responseCode\":0}");
    }

    void shouldReturnVerificationWithoutStatus() {
        stub(put(urlEqualTo("/api/v1/transaction/verify")), 200, "{\"data\":{},\"responseCode\":0}");
    }

    void shouldRefundPayment() {
        stub(post(urlEqualTo("/api/v1/transaction/refund")), 201, """
                {"data":[{"orderId":987654321,"sessionId":"session-1","amount":500,"description":"Zwrot","status":true,"message":"success"}],"responseCode":0}
                """);
    }

    void shouldConfirmNoRefunds() {
        stub(post(urlEqualTo("/api/v1/transaction/refund")), 201, "{\"data\":[],\"responseCode\":0}");
    }

    void shouldConfirmRefundWithoutData() {
        stub(post(urlEqualTo("/api/v1/transaction/refund")), 201, "{\"responseCode\":0}");
    }

    void shouldConfirmRejectedRefund() {
        stub(post(urlEqualTo("/api/v1/transaction/refund")), 201, """
                {"data":[{"orderId":987654321,"sessionId":"session-1","amount":500,"description":"Zwrot","status":false,"message":"Amount too high"}],"responseCode":0}
                """);
    }

    void shouldDenyCardChargeAccess() {
        stub(post(urlEqualTo("/api/v1/card/charge")), 401, "{\"error\":\"Incorrect authentication\",\"code\":401}");
    }

    void shouldRejectRefundWithConflict() {
        stub(post(urlEqualTo("/api/v1/transaction/refund")), 409, """
                {"error":[{"orderId":987654321,"sessionId":"session-1","amount":500,"description":"Zwrot","status":false,"message":"Insufficient funds"}],"code":409}
                """);
    }

    void shouldGrantApiAccess() {
        stub(get(urlEqualTo("/api/v1/testAccess")), 200, "{\"data\":true,\"error\":\"\"}");
    }

    void shouldDenyApiAccess() {
        stub(get(urlEqualTo("/api/v1/testAccess")), 401, "{\"error\":\"Incorrect authentication\",\"code\":401}");
    }

    void shouldReturnPaymentMethods() {
        stub(get(urlPathEqualTo("/api/v1/payment/methods/pl")), 200, """
                {"data":[{"name":"BLIK","id":154,"group":"Blik","subgroup":"Blik","status":true,"imgUrl":"https://img/blik.png",
                "mobileImgUrl":"https://img/blik-m.png","mobile":true,
                "availabilityHours":{"mondayToFriday":"00-24","saturday":"00-24","sunday":"00-24"}}],"agreements":["regulamin"],"responseCode":""}
                """);
    }

    void shouldReturnTransaction() {
        stub(get(urlEqualTo("/api/v1/transaction/by/sessionId/session-1")), 200, """
                {"data":{"statement":"p24-A1","orderId":987654321,"sessionId":"session-1","status":2,"amount":1234,"currency":"PLN",
                "date":"202612121200","dateOfTransaction":"202612121201","clientEmail":"jan@example.com","accountMD5":"md5",
                "paymentMethod":154,"description":"Zakup","clientName":"Jan Kowalski","clientAddress":"Prosta 1",
                "clientCity":"Poznan","clientPostcode":"60-001","batchId":555,"fee":"0.25"},"responseCode":0}
                """);
    }

    void shouldNotFindTransaction() {
        stub(get(urlPathEqualTo("/api/v1/transaction/by/sessionId/session-1")), 404, "{\"error\":\"Transaction not found\",\"code\":404}");
    }

    void shouldReturnRefunds() {
        stub(get(urlEqualTo("/api/v1/refund/by/orderId/987654321")), 200, """
                {"data":{"orderId":987654321,"sessionId":"session-1","amount":1234,"currency":"PLN",
                "refunds":[{"batchId":777,"requestId":"request-1","date":"20261212","login":"api","description":"Zwrot","status":3,"amount":500}]},"responseCode":0}
                """);
    }

    void shouldNotFindRefunds() {
        stub(get(urlEqualTo("/api/v1/refund/by/orderId/987654321")), 404, "{\"error\":\"Refund not found\",\"code\":404}");
    }

    void shouldReturnCardInfo() {
        stub(get(urlEqualTo("/api/v1/card/info/987654321")), 200, """
                {"data":{"refId":"ref-1","bin":411111,"mask":"xxxx-1111","cardType":"VISA","cardDate":"122030","hash":"card-hash"},"responseCode":0}
                """);
    }

    void shouldChargeCard() {
        stub(post(urlEqualTo("/api/v1/card/charge")), 200, "{\"data\":{\"orderId\":987654321},\"responseCode\":0}");
    }

    void shouldRequire3dsForCardCharge() {
        stub(post(urlEqualTo("/api/v1/card/chargeWith3ds")), 201, "{\"data\":{\"orderId\":987654321,\"redirectUrl\":\"https://3ds.example.com\"},\"responseCode\":0}");
    }

    void shouldPayByCard() {
        stub(post(urlEqualTo("/api/v1/card/pay")), 200, "{\"data\":{\"orderId\":987654321},\"responseCode\":0}");
    }

    void shouldChargeBlikByCode() {
        stub(post(urlEqualTo("/api/v1/paymentMethod/blik/chargeByCode")), 201, "{\"data\":{\"orderId\":987654321,\"message\":\"success\"},\"responseCode\":0}");
    }

    void shouldChargeBlikByAlias() {
        stub(post(urlEqualTo("/api/v1/paymentMethod/blik/chargeByAlias")), 201, "{\"data\":{\"orderId\":987654321,\"message\":\"success\"},\"responseCode\":0}");
    }

    void shouldRejectAmbiguousBlikAlias() {
        stub(post(urlEqualTo("/api/v1/paymentMethod/blik/chargeByAlias")), 409, "{\"error\":\"Alias is ambiguous\",\"code\":51}");
    }

    void shouldRejectAmbiguousBlikAliasWithAlternatives() {
        stub(post(urlEqualTo("/api/v1/paymentMethod/blik/chargeByAlias")), 409, """
                {"error":{"message":"Alias is ambiguous","alternativeKeys":[
                {"alternativeKey":"key-1","label":"PKO BP"},{"alternativeKey":"key-2","label":"mBank"}]},"code":51}
                """);
    }

    void shouldReturnBlikAliases(String path) {
        stub(get(urlEqualTo(path)), 200, """
                {"data":[{"value":"alias-1","type":"UID","status":"REGISTERED","expirationDate":"2027-12-31T00:00:00Z"}],"responseCode":0}
                """);
    }

    void shouldNotFindBlikAliases() {
        stub(get(urlPathEqualTo("/api/v1/paymentMethod/blik/getAliasesByEmail/jan%40example.com")), 404, "{\"error\":\"Alias not found\",\"code\":404}");
    }

    void shouldReturnTransactionHistory() {
        stub(get(urlPathEqualTo("/api/v1/report/history")), 200, """
                {"data":[{"type":"transaction","amount":1234,"currency":"PLN",
                "details":[{"dateIn":"20261201","dateOut":"20261202","batchId":555,"commision":25,"charge":1234,"refund":0}]}],
                "token":"next-page","responseCode":0,"pageInformation":[{"recordsOnPage":1,"recordsAll":2,"pageCount":2}]}
                """);
    }

    void shouldReturnLastTransactionHistoryPage() {
        stub(get(urlEqualTo("/api/v1/report/history/next-page")), 200, """
                {"data":[],"token":"","responseCode":0,"pageInformation":[{"recordsOnPage":0,"recordsAll":2,"pageCount":2}]}
                """);
    }

    void shouldReturnBatchDetails() {
        stub(get(urlPathEqualTo("/api/v1/report/batch/details")), 200, """
                {"token":"","responseCode":0,"pageInformation":{"recordsOnPage":1,"recordsAll":1,"pageCount":1},
                "data":[{"overall":{"type":"batch","amount":1234,"currency":"PLN","details":[]},
                "transactions":[{"orderId":987654321}],"refunds":[]}]}
                """);
    }

    void shouldFailWithServerError(String path) {
        stub(any(urlPathEqualTo(path)), 500, "{\"error\":\"Internal error\",\"code\":500}");
    }

    LoggedRequest lastRequestTo(String url) {
        List<LoggedRequest> requests = server.findAll(anyRequestedFor(urlEqualTo(url)));
        if (requests.isEmpty()) {
            throw new AssertionError("No request was sent to " + url);
        }
        return requests.get(requests.size() - 1);
    }

    List<LoggedRequest> allRequests() {
        return server.findAll(anyRequestedFor(anyUrl()));
    }

    private void stub(MappingBuilder request, int status, String body) {
        server.stubFor(request
                .withHeader("Authorization", equalTo(EXPECTED_AUTHORIZATION))
                .willReturn(aResponse()
                        .withStatus(status)
                        .withHeader("Content-Type", "application/json")
                        .withBody(body)));
    }
}

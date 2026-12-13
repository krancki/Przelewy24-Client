## Requirements

* Java 21 or newer,
* Jackson 3 (`tools.jackson.core:jackson-databind`) on your classpath; the library declares it as `provided`, so your application decides the version,
* SLF4J 2 for logging.

## Simply an example of use:
### Create bean of Przelewy24ApiClient and provide Przelewy24Properties


    @Configuration
        class Przelewy24ClientConfiguration {
    
        @Profile(Profiles.REAL_PRZELEWY_CLIENT)
        @Bean
        Przelewy24Properties przelewy24Properties(
                @Value("${przelewy24.crc}") String crc,
                @Value("${przelewy24.reports-key}") String reportsKey,
                @Value("${przelewy24.api-url}") String apiAddress,
                @Value("${przelewy24.account-id}") int merchantId,
                @Value("${przelewy24.pos-id}") int posId,
                @Value("${przelewy24.redirect-user-to-url-after-payment}") String redirectUserToUrlAfterPayment,
                @Value("${przelewy24.url-to-update-payment-status}") String urlToUpdatePaymentStatus,
                @Value("${przelewy24.url-to-update-refund-status}") String urlToUpdateRefundStatus
        ) {
            Przelewy24Properties przelewy24Properties = new Przelewy24Properties(
                    crc,
                    reportsKey,
                    apiAddress,
                    MerchantDetails.builder()
                            .merchantId(new MerchantId(merchantId))
                            .posId(new PosId(posId))
                            .build(),
                    redirectUserToUrlAfterPayment,
                    urlToUpdatePaymentStatus,
                    urlToUpdateRefundStatus
            );
            return przelewy24Properties;
        }
    
    
        @Bean
        Przelewy24ApiClient getPrzelewy24Client(Przelewy24Properties przelewy24Properties) {
            return Przelewy24ApiClientFactory.builder()
                    .properties(przelewy24Properties)
                    .requestTimeout(Duration.ofSeconds(30))   // optional, default 30 s
                    .build();
        }
    
    
        @Profile(Profiles.FAKE_PRZELEWY_CLIENT)
        @Bean
        Przelewy24ApiClient getNotRealPrzelewy24Client() {
            log.warn("Not real implementation of Przelewy24Client has been activated");
            return Przelewy24ApiClientFactory.inMemory();
        }
    }

`httpClient(...)` and `objectMapper(...)` are optional too. By default the library uses its own `HttpClient` (10 s connect timeout)
and its own Jackson `JsonMapper`, so global settings of your application's mapper (e.g. a snake_case naming strategy)
cannot change the requests sent to Przelewy24.

### 2. An example how to use:
    public PaymentToken prepareNewPayment(PurchaseOwnerId purchaseOwnerId, PurchaseId purchaseId, NewTransactionRequest createPurchaseRequest) {

        Purchase purchase = purchaseFinder.getPurchaseById(purchaseOwnerId, purchaseId);  <-- Your domain object
        ClientDetails clientDetails = purchase.getClientDetails();  <-- Your domain object

        RegistryTransferData registryNewTransfer = RegistryTransferData.builder()
                .withPurchaseId(PaymentPurchaseId.of(purchase.getId().getValue().toString()))
                .customerDetails(CustomerDetails.builder()
                        .email(clientDetails.getEMail().getValue())
                        .country("PL")
                        .lang("pl")
                        .phone(clientDetails.getPhoneNumber().getFormattedNumber())
                        .build())
                .paymentDetails(
                        PaymentDetails.builder()
                                .price(purchase.getTotalPrice())
                                .currency("PLN")
                                .transactionDescription("Zakup: " + getDescriptionFromProduct(purchase.getItems()))
                                .method(createPurchaseRequest.paymentMethod())
                                .regulationAccept(createPurchaseRequest.regulationAccepted())
                                .build())
                .build();


        return przelewy24Client.registryNewTransfer(registryNewTransfer);
    }
### 3. An example of application.yml 
    przelewy24:
        crc: crcTest
        reports-key: raportKeyTest
        order-key: orderKey
        account-id: 10000
        pos-id: 10000
        api-url: https://sandbox.przelewy24.pl
        redirect-user-to-url-after-payment: "http://localhost:5173"
        url-to-update-payment-status: "http://localhost:5173/public-api/purchase/update/status"
        url-to-update-refund-status: "http://localhost:5173/public-api/purchase/update/refund/status"

## Security: verify every notification from Przelewy24

The endpoint configured as `url-to-update-payment-status` is public, so anyone can call it.
Never mark an order as paid based on the notification alone:

1. Verify the notification signature with `Przelewy24NotificationVerifier`.
2. Call `verifyPayment` with the amount and currency **taken from your own database**, not from the notification.

```java
@PostMapping("/public-api/purchase/update/status")
ResponseEntity<Void> paymentStatus(@RequestBody PaymentNotification notification) {
    if (!notificationVerifier.isValid(notification)) {
        return ResponseEntity.badRequest().build();
    }
    Purchase purchase = purchaseFinder.getBySessionId(notification.sessionId());
    PaymentVerificationStatus status = przelewy24Client.verifyPayment(new VerificationData(
            notification.sessionId(),
            purchase.getTotalPrice(),        // from your database
            purchase.getCurrency(),          // from your database
            notification.orderId()));
    ...
}
```

`Przelewy24NotificationVerifier` also verifies `RefundNotification`, `CardPaymentNotification` and `CardPaymentFailureNotification`.
`BlikPaymentNotification` and `BlikAliasUpdateNotification` are provided as models only, because Przelewy24 does not document a signature for them.
Anyone can send such a notification to your endpoint, so treat it only as a hint that something changed:

* never mark an order as paid based on `BlikPaymentNotification`, confirm the payment with `findTransaction` and `verifyPayment` first,
* never save an alias from `BlikAliasUpdateNotification` without checking it with `getBlikAliasesByEmail`.

Przelewy24 also recommends accepting notifications only from its servers:

```java
if (!Przelewy24NotificationSource.isTrustedAddress(request.getRemoteAddr())) {
    return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
}
```

`request.getRemoteAddr()` is the right value only when the application receives connections directly.
Behind a reverse proxy or load balancer it is the proxy address, so take the address your proxy forwards instead,
for example the last entry it appends to `X-Forwarded-For` or the value of `X-Real-IP`.
Never take the first entry of `X-Forwarded-For`, because the client sets it and can fake a Przelewy24 address.
In Spring Boot, `server.forward-headers-strategy=native` (or `framework`) makes `getRemoteAddr()` return the forwarded address,
but only enable it when every request reaches the application through your proxy.
The address check is an extra layer: the signature check above is what actually proves the notification comes from Przelewy24.

To receive the additional card and BLIK notifications, pass `urlCardPaymentNotification` as the 8th argument of `Przelewy24Properties`.

Your notification handlers should be idempotent: a correctly signed notification can be delivered again (Przelewy24 retries, or someone replays it), and processing it twice must not ship the order twice or refund twice.

If you pass your own `HttpClient` to `Przelewy24ApiClientFactory`, do not enable `followRedirects`: the client sends your API key in the `Authorization` header and would repeat it to wherever a redirect points.
The default client never follows redirects.

Other rules enforced by the library:

* amounts must be positive and have at most 2 decimal places, otherwise `Przelewy24InvalidAmountException` is thrown before anything is sent,
* `toString()` of `Przelewy24Properties`, `Card`, `SchemeToken`, `CardPaymentData` and `BlikCodeChargeData` never contains the CRC key, API key, card number, CVV or BLIK code,
* `toString()` of `TransactionDetails`, `CardInfo`, `CardPaymentNotification` and `BlikAliasUpdateNotification` leaves out customer data (e-mail, name, address, account hash) and reusable card or alias references (`refId`, card `hash`, alias value), so logging these objects does not leak them,
* every request has a 30 s timeout (`requestTimeout(...)` in `Przelewy24ApiClientFactory`),
* a non-2xx answer from Przelewy24 is reported as `Przelewy24ApiException` (HTTP status and P24 error message, never the full response body),
* a response that cannot be read, or that lacks the expected `data`, is also reported as `Przelewy24ApiException` (status code of the response, the parsing error as the cause),
* `verifyPayment` returns `FAILURE` only when Przelewy24 rejects the verification (HTTP 400, for example a wrong amount, or a status other than `success`); any other error, such as HTTP 401 or 5xx, throws `Przelewy24ApiException`, so a configuration problem or an outage is never mistaken for a rejected payment.
* `refundPayment` reports success only when Przelewy24 confirms every requested refund; an empty or incomplete confirmation is reported as `FAILURE` with the number of confirmed refunds,
* an HTTP 401 error explains its likely cause: for the services enabled on every account (transaction registration, verification, refund, payment methods, transaction lookup, access test) it points to wrong credentials, and for the services Przelewy24 enables on request (cards, BLIK, reports, offline transfer, split payment, refund lookup) it says the service may not be enabled for your account.

## Available operations

| Facade method | Przelewy24 endpoint |
|---|---|
| `registryNewTransfer(RegistryTransferData)` | `POST /api/v1/transaction/register` |
| `registryNewSplitPaymentTransfer(SplitPaymentTransferData)` | `POST /api/v1/transaction/register/splitpayment` |
| `registryOfflineTransfer(TransactionToken)` | `POST /api/v1/transaction/registerOffline` |
| `verifyPayment(VerificationData)` | `PUT /api/v1/transaction/verify` |
| `refundPayment(RefundPaymentData)` | `POST /api/v1/transaction/refund` |
| `hasApiAccess()` | `GET /api/v1/testAccess` |
| `getPaymentMethods(PaymentMethodsQuery)` → methods and agreements | `GET /api/v1/payment/methods/{lang}` |
| `findTransaction(PaymentPurchaseId)` | `GET /api/v1/transaction/by/sessionId/{sessionId}` |
| `findRefunds(OrderId)` | `GET /api/v1/refund/by/orderId/{orderId}` |
| `findCardInfo(OrderId)` | `GET /api/v1/card/info/{orderId}` |
| `chargeCard(TransactionToken)` | `POST /api/v1/card/charge` |
| `chargeCardWith3ds(TransactionToken)` | `POST /api/v1/card/chargeWith3ds` |
| `payByCard(CardPaymentData)` | `POST /api/v1/card/pay` (requires PCI DSS) |
| `chargeBlikByCode(BlikCodeChargeData)` | `POST /api/v1/paymentMethod/blik/chargeByCode` |
| `chargeBlikByAlias(BlikAliasChargeData)` | `POST /api/v1/paymentMethod/blik/chargeByAlias` |
| `getBlikAliasesByEmail(String)` / `getCustomBlikAliasesByEmail(String)` | `GET /api/v1/paymentMethod/blik/getAliasesByEmail/{email}[/custom]` |
| `getTransactionHistory(TransactionHistoryQuery)` / `(ReportPageToken)` | `GET /api/v1/report/history[/{token}]` |
| `getBatchDetails(BatchId)` / `(ReportPageToken)` | `GET /api/v1/report/batch/details[/{token}]` |

### Narrow interfaces

`Przelewy24ApiClient` extends one interface per API area, so a service can depend only on what it uses:

| Interface | Operations |
|---|---|
| `Przelewy24TransactionApi` | register, split payment, offline, verify, refund, test access, transaction and refund lookups |
| `Przelewy24PaymentMethodsApi` | payment methods |
| `Przelewy24CardApi` | card info, charge, charge with 3DS, card payment |
| `Przelewy24BlikApi` | BLIK charge by code / alias, aliases |
| `Przelewy24ReportApi` | transaction history, batch details |

```java
@Bean
Przelewy24BlikApi przelewy24BlikApi(Przelewy24ApiClient przelewy24ApiClient) {
    return przelewy24ApiClient;
}
```

### Cards one-click and BLIK

Card charges (`chargeCard`, `chargeCardWith3ds`) and `chargeBlikByAlias` need the card reference number or the BLIK alias in `methodRefId` of the registered transaction.
BLIK charges also need the customer's IP and browser (`PSU`):

```java
RegistryTransferData transfer = RegistryTransferData.builder()
        .withPurchaseId(PaymentPurchaseId.of(purchaseId))
        .customerDetails(customerDetails)
        .paymentDetails(PaymentDetails.builder()
                .price(totalPrice)
                .currency("PLN")
                .transactionDescription("Zakup")
                .method(PaymentMethod.BLIK)          // or .methodId(303) with an id from getPaymentMethods, or .withoutMethod()
                .methodRefId(blikAlias)              // card refId or BLIK alias
                .transferLabel("Zamowienie 42")      // max 20 characters
                .build())
        .additionalDetails(AdditionalDetails.ofPsu(new AdditionalDetails.PSU(customerIp, userAgent)))
        .build();
```

When a BLIK alias is linked to more than one banking app, `chargeBlikByAlias` throws `BlikAliasAmbiguousException`.
Let the customer pick an app from `getAlternativeKeys()` and charge again with `.byAlternativeKey(key)`. Do not store these keys, they change.

### Step builders

Every request object has a step builder, so required fields cannot be skipped, e.g.:

```java
przelewy24Client.chargeBlikByCode(BlikCodeChargeData.builder()
        .token(paymentToken.toTransactionToken())
        .blikCode(blikCodeFromUser)
        .alias(BlikAlias.of("customer-42", "Moje konto"))   // optional
        .recurring(BlikRecurring.builder()                   // available only after alias()
                .type("M")
                .expirationDate(OffsetDateTime.now().plusYears(1))
                .build())
        .build());
```

## How to run a fake implementation for local run:
    @Profile(Profiles.FAKE_PRZELEWY_CLIENT)
    @Bean
    Przelewy24ApiClient getNotRealPrzelewy24Client() {
        log.warn("Not real implementation of Przelewy24Client has been activated");
        return Przelewy24ApiClientFactory.inMemory();
    }

**Warning:** `InMemoryPrzelewy24ApiClient` accepts every payment. Make sure its profile can never be active in production.

## How to test End to End with WireMock:

    wireMockServer.stubFor(post(urlPathMatching("/przelewy24/api/v1/transaction/register"))
        .withHeader("Content-Type", equalTo("application/json"))
        .withHeader("Authorization", equalTo("Basic YourBasicAuth"))
        .willReturn(aResponse()
        .withStatus(201)
        .withHeader("Content-Type", "application/json")
        .withBody(objectMapper.writeValueAsString(new Przelewy24Response(new Przelewy24Token("UrlTokenPrzelewy"), 200))
        )));
    

    String YourBasicAuth = przelewy24Properties.getMerchantDetails().getPosId().getValue() + ":" + przelewy24Properties.getReportsKey();
        return Base64.getEncoder().encodeToString(auth.getBytes());



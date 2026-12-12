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
        Przelewy24ApiClient getPrzelewy24Client(Przelewy24Properties przelewy24Properties, ObjectMapper objectMapper, HttpClient httpClient) {
            return new DefaultPrzelewy24ApiApiClient(httpClient, przelewy24Properties, objectMapper);
        }
    
    
        @Profile(Profiles.FAKE_PRZELEWY_CLIENT)
        @Bean
        Przelewy24ApiClient getNotRealPrzelewy24Client() {
            log.warn("Not real implementation of Przelewy24Client has been activated");
            return new InMemoryPrzelewy24ApiClient();
        }
    }

### 2. An example how to use:
    public PaymentToken prepareNewPayment(PurchaseOwnerId purchaseOwnerId, PurchaseId purchaseId, NewTransactionRequest createPurchaseRequest) {

        Purchase purchase = purchaseFinder.getPurchaseById(purchaseOwnerId, purchaseId);  <-- Your domain object
        ClientDetails clientDetails = purchase.getClientDetails();  <-- Your domain object

        RegistryTransferData registryNewTransfer = RegistryTransferData.builder()
                .withPurchaseId(PaymentPurchaseId.of(purchase.getId().getValue().toString()))
                .customerDetails(CustomerDetails.builder()
                        .email(clientDetails.getEMail().getValue())
                        .country("PL")
                        .lang("PL")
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

Other rules enforced by the library:

* amounts must be positive and have at most 2 decimal places, otherwise `Przelewy24InvalidAmountException` is thrown before anything is sent,
* `toString()` of `Przelewy24Properties`, `Card`, `SchemeToken`, `CardPaymentData` and `BlikCodeChargeData` never contains the CRC key, API key, card number, CVV or BLIK code,
* every request has a 30 s timeout (configurable through the 4-argument constructor),
* a non-2xx answer from Przelewy24 is reported as `Przelewy24ApiException` (HTTP status and P24 error message, never the full response body).

## Available operations

| Facade method | Przelewy24 endpoint |
|---|---|
| `registryNewTransfer(RegistryTransferData)` | `POST /api/v1/transaction/register` |
| `registryNewSplitPaymentTransfer(SplitPaymentTransferData)` | `POST /api/v1/transaction/register/splitpayment` |
| `registryOfflineTransfer(TransactionToken)` | `POST /api/v1/transaction/registerOffline` |
| `verifyPayment(VerificationData)` | `PUT /api/v1/transaction/verify` |
| `refundPayment(RefundPaymentData)` | `POST /api/v1/transaction/refund` |
| `hasApiAccess()` | `GET /api/v1/testAccess` |
| `getPaymentMethods(PaymentMethodsQuery)` | `GET /api/v1/payment/methods/{lang}` |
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
        return new InMemoryPrzelewy24ApiClient();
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
    

    String YourBasicAuth = przelewy24Properties.getMerchantDetails().getMerchantId().getValue() + ":" + przelewy24Properties.getReportsKey();
        return Base64.getEncoder().encodeToString(auth.getBytes());



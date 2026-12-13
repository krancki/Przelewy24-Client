package pl.doubleByte.przelewy24;

import pl.doubleByte.przelewy24.facade.CardPaymentData;
import pl.doubleByte.przelewy24.facade.RefundPaymentData;
import pl.doubleByte.przelewy24.facade.RefundRequestId;
import pl.doubleByte.przelewy24.facade.OrderId;
import pl.doubleByte.przelewy24.facade.RegistryTransferData;
import pl.doubleByte.przelewy24.facade.SplitPaymentDetails;
import pl.doubleByte.przelewy24.facade.SplitPaymentTransferData;
import pl.doubleByte.przelewy24.facade.TransactionToken;
import pl.doubleByte.przelewy24.facade.VerificationData;
import pl.doubleByte.przelewy24.models.AdditionalDetails;
import pl.doubleByte.przelewy24.models.CustomerDetails;
import pl.doubleByte.przelewy24.models.PaymentDetails;
import pl.doubleByte.przelewy24.models.PaymentMethod;
import pl.doubleByte.przelewy24.models.PaymentPurchaseId;
import pl.doubleByte.przelewy24.models.RefundsId;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;

final class SampleRequests {

    static final String SESSION_ID = "session-1";
    static final String TOKEN = "TOKEN-123";
    static final long ORDER_ID = 987654321L;

    private SampleRequests() {
    }

    static RegistryTransferData registryTransfer() {
        return registryTransfer(new BigDecimal("12.34"));
    }

    static RegistryTransferData registryTransfer(BigDecimal price) {
        return RegistryTransferData.builder()
                .withPurchaseId(PaymentPurchaseId.of(SESSION_ID))
                .customerDetails(customer())
                .paymentDetails(paymentDetails(price, null))
                .build();
    }

    static RegistryTransferData registryTransfer(PaymentDetails paymentDetails) {
        return RegistryTransferData.builder()
                .withPurchaseId(PaymentPurchaseId.of(SESSION_ID))
                .customerDetails(customer())
                .paymentDetails(paymentDetails)
                .build();
    }

    static RegistryTransferData registryTransferWithAdditional(AdditionalDetails additionalDetails) {
        return RegistryTransferData.builder()
                .withPurchaseId(PaymentPurchaseId.of(SESSION_ID))
                .customerDetails(customer())
                .paymentDetails(paymentDetails(new BigDecimal("12.34"), null))
                .additionalDetails(additionalDetails)
                .build();
    }

    static PaymentDetails.MethodStep paymentDetails() {
        return PaymentDetails.builder()
                .price(new BigDecimal("12.34"))
                .currency("PLN")
                .transactionDescription("Zakup");
    }

    static RegistryTransferData registryTransferWithShipping(BigDecimal shippingCost) {
        return RegistryTransferData.builder()
                .withPurchaseId(PaymentPurchaseId.of(SESSION_ID))
                .customerDetails(customer())
                .paymentDetails(paymentDetails(new BigDecimal("12.34"), shippingCost))
                .build();
    }

    static SplitPaymentTransferData splitPaymentTransfer() {
        return SplitPaymentTransferData.builder()
                .withPurchaseId(PaymentPurchaseId.of(SESSION_ID))
                .customerDetails(customer())
                .paymentDetails(paymentDetails(new BigDecimal("12.34"), null))
                .splitPaymentDetails(SplitPaymentDetails.builder()
                        .vatAmount(new BigDecimal("2.31"))
                        .invoiceNumber("FV/1/2026")
                        .nip("5260250995")
                        .iban("PL61109010140000071219812874")
                        .build())
                .build();
    }

    static VerificationData verification() {
        return new VerificationData(SESSION_ID, new BigDecimal("12.34"), "PLN", ORDER_ID);
    }

    static RefundPaymentData refund() {
        return new RefundPaymentData(
                RefundRequestId.of(UUID.fromString("00000000-0000-0000-0000-000000000001")),
                RefundsId.of(UUID.fromString("00000000-0000-0000-0000-000000000002")),
                List.of(new RefundPaymentData.RefundCartItem(new OrderId(ORDER_ID), PaymentPurchaseId.of(SESSION_ID), new BigDecimal("5.00"), "Zwrot"))
        );
    }

    static CardPaymentData cardPayment(String cardNumber, String cvv) {
        return CardPaymentData.builder()
                .transactionToken(TransactionToken.of(TOKEN))
                .cardNumber(cardNumber)
                .expiryDate(YearMonth.of(2030, 12))
                .cvv(cvv)
                .cardHolderName("Jan Kowalski")
                .build();
    }

    private static CustomerDetails customer() {
        return CustomerDetails.builder()
                .email("jan@example.com")
                .country("PL")
                .lang("pl")
                .build();
    }

    private static PaymentDetails paymentDetails(BigDecimal price, BigDecimal shippingCost) {
        PaymentDetails.OptionalStep step = PaymentDetails.builder()
                .price(price)
                .currency("PLN")
                .transactionDescription("Zakup")
                .method(PaymentMethod.BLIK)
                .regulationAccept(true);
        if (shippingCost != null) {
            step.shippingCost(shippingCost);
        }
        return step.build();
    }
}

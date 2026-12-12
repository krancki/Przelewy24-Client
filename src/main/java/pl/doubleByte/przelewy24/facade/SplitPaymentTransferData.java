package pl.doubleByte.przelewy24.facade;

import lombok.Value;
import pl.doubleByte.przelewy24.models.CartItem;
import pl.doubleByte.przelewy24.models.CustomerDetails;
import pl.doubleByte.przelewy24.models.PaymentDetails;
import pl.doubleByte.przelewy24.models.PaymentPurchaseId;

import java.util.List;
import java.util.Optional;

@Value
public class SplitPaymentTransferData {
    PaymentPurchaseId purchaseId;
    CustomerDetails customerDetails;
    PaymentDetails paymentDetails;
    SplitPaymentDetails splitPaymentDetails;
    List<CartItem> cartItems;

    private SplitPaymentTransferData(
            PaymentPurchaseId purchaseId,
            CustomerDetails customerDetails,
            PaymentDetails paymentDetails,
            SplitPaymentDetails splitPaymentDetails,
            List<CartItem> cartItems
    ) {
        this.purchaseId = purchaseId;
        this.customerDetails = customerDetails;
        this.paymentDetails = paymentDetails;
        this.splitPaymentDetails = splitPaymentDetails;
        this.cartItems = cartItems;
    }

    public Optional<List<CartItem>> getCartItems() {
        return Optional.ofNullable(cartItems);
    }

    public RegistryTransferData toRegistryTransferData() {
        RegistryTransferData.OptionalStep step = RegistryTransferData.builder()
                .withPurchaseId(purchaseId)
                .customerDetails(customerDetails)
                .paymentDetails(paymentDetails);
        if (cartItems != null) {
            step.cartItems(cartItems);
        }
        return step.build();
    }

    public static PurchaseIdStep builder() {
        return new Builder();
    }

    public interface PurchaseIdStep {
        CustomerDetailsStep withPurchaseId(PaymentPurchaseId purchaseId);
    }

    public interface CustomerDetailsStep {
        PaymentDetailsStep customerDetails(CustomerDetails customerDetails);
    }

    public interface PaymentDetailsStep {
        SplitPaymentDetailsStep paymentDetails(PaymentDetails paymentDetails);
    }

    public interface SplitPaymentDetailsStep {
        OptionalStep splitPaymentDetails(SplitPaymentDetails splitPaymentDetails);
    }

    public interface OptionalStep {
        OptionalStep cartItems(List<CartItem> cartItems);

        SplitPaymentTransferData build();
    }

    private static class Builder implements PurchaseIdStep, CustomerDetailsStep, PaymentDetailsStep, SplitPaymentDetailsStep, OptionalStep {
        private PaymentPurchaseId purchaseId;
        private CustomerDetails customerDetails;
        private PaymentDetails paymentDetails;
        private SplitPaymentDetails splitPaymentDetails;
        private List<CartItem> cartItems;

        @Override
        public CustomerDetailsStep withPurchaseId(PaymentPurchaseId purchaseId) {
            this.purchaseId = purchaseId;
            return this;
        }

        @Override
        public PaymentDetailsStep customerDetails(CustomerDetails customerDetails) {
            this.customerDetails = customerDetails;
            return this;
        }

        @Override
        public SplitPaymentDetailsStep paymentDetails(PaymentDetails paymentDetails) {
            this.paymentDetails = paymentDetails;
            return this;
        }

        @Override
        public OptionalStep splitPaymentDetails(SplitPaymentDetails splitPaymentDetails) {
            this.splitPaymentDetails = splitPaymentDetails;
            return this;
        }

        @Override
        public OptionalStep cartItems(List<CartItem> cartItems) {
            this.cartItems = cartItems;
            return this;
        }

        @Override
        public SplitPaymentTransferData build() {
            return new SplitPaymentTransferData(purchaseId, customerDetails, paymentDetails, splitPaymentDetails, cartItems);
        }
    }
}

package pl.doubleByte.przelewy24.models;

import lombok.Value;

import java.math.BigDecimal;
import java.util.Optional;

@Value
public class PaymentDetails {
    private static final int MAX_TRANSFER_LABEL_LENGTH = 20;

    BigDecimal price;
    String currency;
    String transactionDescription;
    PaymentMethod method;
    Integer methodId;

    BigDecimal shippingCost;
    Integer transactionTimeLimit;
    Integer paymentType;
    boolean regulationAccept;
    boolean waitForResult;
    String methodRefId;
    String transferLabel;

    private PaymentDetails(BigDecimal price, String currency, String transactionDescription, PaymentMethod method,
                           Integer methodId, BigDecimal shippingCost, Integer transactionTimeLimit, Integer paymentType,
                           boolean regulationAccept, boolean waitForResult, String methodRefId, String transferLabel) {
        if (transferLabel != null && transferLabel.length() > MAX_TRANSFER_LABEL_LENGTH) {
            throw new IllegalArgumentException("Transfer label must have at most " + MAX_TRANSFER_LABEL_LENGTH + " characters");
        }
        this.price = price;
        this.currency = currency;
        this.transactionDescription = transactionDescription;
        this.method = method;
        this.methodId = methodId;
        this.shippingCost = shippingCost;
        this.transactionTimeLimit = transactionTimeLimit;
        this.paymentType = paymentType;
        this.regulationAccept = regulationAccept;
        this.waitForResult = waitForResult;
        this.methodRefId = methodRefId;
        this.transferLabel = transferLabel;
    }

    public Optional<PaymentMethod> getMethod() {
        return Optional.ofNullable(method);
    }

    public Optional<Integer> getMethodId() {
        return Optional.ofNullable(methodId);
    }

    public Optional<BigDecimal> getShippingCost() {
        return Optional.ofNullable(shippingCost);
    }

    public Optional<Integer> getTransactionTimeLimit() {
        return Optional.ofNullable(transactionTimeLimit);
    }

    public Optional<Integer> getPaymentType() {
        return Optional.ofNullable(paymentType);
    }

    public Optional<Boolean> getRegulationAccept() {
        return Optional.of(regulationAccept);
    }

    public Optional<String> getMethodRefId() {
        return Optional.ofNullable(methodRefId);
    }

    public Optional<String> getTransferLabel() {
        return Optional.ofNullable(transferLabel);
    }

    public static PriceStep builder() {
        return new Builder();
    }

    public interface PriceStep {
        CurrencyStep price(BigDecimal price);
    }

    public interface CurrencyStep {
        TransactionDescriptionStep currency(String currency);
    }

    public interface TransactionDescriptionStep {
        MethodStep transactionDescription(String transactionDescription);
    }

    public interface MethodStep {
        OptionalStep method(PaymentMethod method);

        OptionalStep methodId(int methodId);

        OptionalStep withoutMethod();
    }

    public interface OptionalStep {
        OptionalStep waitForResult(boolean waitForResult);

        OptionalStep shippingCost(BigDecimal shippingCost);

        OptionalStep transactionTimeLimit(Integer transactionTimeLimit);

        OptionalStep paymentType(Integer paymentType);

        OptionalStep regulationAccept(boolean regulationAccept);

        OptionalStep methodRefId(String methodRefId);

        OptionalStep transferLabel(String transferLabel);

        PaymentDetails build();
    }

    private static class Builder implements PriceStep, CurrencyStep, TransactionDescriptionStep, MethodStep, OptionalStep {
        private BigDecimal price;
        private String currency;
        private String transactionDescription;
        private PaymentMethod method;
        private Integer methodId;

        private Integer transactionTimeLimit;
        private Integer paymentType;
        private boolean regulationAccept;
        private boolean waitForResult;
        private BigDecimal shippingCost;
        private String methodRefId;
        private String transferLabel;

        @Override
        public CurrencyStep price(BigDecimal price) {
            this.price = price;
            return this;
        }

        @Override
        public TransactionDescriptionStep currency(String currency) {
            this.currency = currency;
            return this;
        }

        @Override
        public MethodStep transactionDescription(String transactionDescription) {
            this.transactionDescription = transactionDescription;
            return this;
        }

        @Override
        public OptionalStep method(PaymentMethod method) {
            this.method = method;
            return this;
        }

        @Override
        public OptionalStep methodId(int methodId) {
            this.methodId = methodId;
            return this;
        }

        @Override
        public OptionalStep withoutMethod() {
            return this;
        }

        @Override
        public OptionalStep waitForResult(boolean waitForResult) {
            this.waitForResult = waitForResult;
            return this;
        }

        @Override
        public OptionalStep shippingCost(BigDecimal shippingCost) {
            this.shippingCost = shippingCost;
            return this;
        }

        @Override
        public OptionalStep transactionTimeLimit(Integer transactionTimeLimit) {
            this.transactionTimeLimit = transactionTimeLimit;
            return this;
        }

        @Override
        public OptionalStep paymentType(Integer paymentType) {
            this.paymentType = paymentType;
            return this;
        }

        @Override
        public OptionalStep regulationAccept(boolean regulationAccept) {
            this.regulationAccept = regulationAccept;
            return this;
        }

        @Override
        public OptionalStep methodRefId(String methodRefId) {
            this.methodRefId = methodRefId;
            return this;
        }

        @Override
        public OptionalStep transferLabel(String transferLabel) {
            this.transferLabel = transferLabel;
            return this;
        }

        @Override
        public PaymentDetails build() {
            return new PaymentDetails(price, currency, transactionDescription, method, methodId, shippingCost,
                    transactionTimeLimit, paymentType, regulationAccept, waitForResult, methodRefId, transferLabel);
        }
    }
}

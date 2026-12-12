package pl.doubleByte.przelewy24.facade;

import lombok.ToString;
import lombok.Value;

import java.time.YearMonth;

@Value
public class CardPaymentData {
    TransactionToken transactionToken;
    @ToString.Exclude
    String cardNumber;
    YearMonth expiryDate;
    @ToString.Exclude
    String cvv;
    String cardHolderName;

    private CardPaymentData(TransactionToken transactionToken, String cardNumber, YearMonth expiryDate, String cvv, String cardHolderName) {
        if (transactionToken == null) throw new IllegalArgumentException("Transaction token is required");
        if (cardNumber == null || !cardNumber.matches("\\d{12,16}")) throw new IllegalArgumentException("Card number must have 12-16 digits");
        if (expiryDate == null) throw new IllegalArgumentException("Card expiry date is required");
        if (cvv == null || !cvv.matches("\\d{3,4}")) throw new IllegalArgumentException("CVV must have 3-4 digits");
        if (cardHolderName == null || cardHolderName.isBlank()) throw new IllegalArgumentException("Card holder name is required");
        this.transactionToken = transactionToken;
        this.cardNumber = cardNumber;
        this.expiryDate = expiryDate;
        this.cvv = cvv;
        this.cardHolderName = cardHolderName;
    }

    public static TransactionTokenStep builder() {
        return new Builder();
    }

    public interface TransactionTokenStep {
        CardNumberStep transactionToken(TransactionToken transactionToken);
    }

    public interface CardNumberStep {
        ExpiryDateStep cardNumber(String cardNumber);
    }

    public interface ExpiryDateStep {
        CvvStep expiryDate(YearMonth expiryDate);
    }

    public interface CvvStep {
        CardHolderNameStep cvv(String cvv);
    }

    public interface CardHolderNameStep {
        BuildStep cardHolderName(String cardHolderName);
    }

    public interface BuildStep {
        CardPaymentData build();
    }

    private static class Builder implements TransactionTokenStep, CardNumberStep, ExpiryDateStep, CvvStep, CardHolderNameStep, BuildStep {
        private TransactionToken transactionToken;
        private String cardNumber;
        private YearMonth expiryDate;
        private String cvv;
        private String cardHolderName;

        @Override
        public CardNumberStep transactionToken(TransactionToken transactionToken) {
            this.transactionToken = transactionToken;
            return this;
        }

        @Override
        public ExpiryDateStep cardNumber(String cardNumber) {
            this.cardNumber = cardNumber;
            return this;
        }

        @Override
        public CvvStep expiryDate(YearMonth expiryDate) {
            this.expiryDate = expiryDate;
            return this;
        }

        @Override
        public CardHolderNameStep cvv(String cvv) {
            this.cvv = cvv;
            return this;
        }

        @Override
        public BuildStep cardHolderName(String cardHolderName) {
            this.cardHolderName = cardHolderName;
            return this;
        }

        @Override
        public CardPaymentData build() {
            return new CardPaymentData(transactionToken, cardNumber, expiryDate, cvv, cardHolderName);
        }
    }
}

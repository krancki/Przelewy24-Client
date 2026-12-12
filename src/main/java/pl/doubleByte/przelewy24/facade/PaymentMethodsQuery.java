package pl.doubleByte.przelewy24.facade;

import lombok.Value;

import java.math.BigDecimal;
import java.util.Optional;

@Value
public class PaymentMethodsQuery {
    PaymentMethodsLanguage language;
    BigDecimal amount;
    String currency;

    private PaymentMethodsQuery(PaymentMethodsLanguage language, BigDecimal amount, String currency) {
        if (language == null) {
            throw new IllegalArgumentException("Language is required");
        }
        this.language = language;
        this.amount = amount;
        this.currency = currency;
    }

    public Optional<BigDecimal> getAmount() {
        return Optional.ofNullable(amount);
    }

    public Optional<String> getCurrency() {
        return Optional.ofNullable(currency);
    }

    public static LanguageStep builder() {
        return new Builder();
    }

    public interface LanguageStep {
        OptionalStep language(PaymentMethodsLanguage language);
    }

    public interface OptionalStep {
        OptionalStep amount(BigDecimal amount);

        OptionalStep currency(String currency);

        PaymentMethodsQuery build();
    }

    private static class Builder implements LanguageStep, OptionalStep {
        private PaymentMethodsLanguage language;
        private BigDecimal amount;
        private String currency;

        @Override
        public OptionalStep language(PaymentMethodsLanguage language) {
            this.language = language;
            return this;
        }

        @Override
        public OptionalStep amount(BigDecimal amount) {
            this.amount = amount;
            return this;
        }

        @Override
        public OptionalStep currency(String currency) {
            this.currency = currency;
            return this;
        }

        @Override
        public PaymentMethodsQuery build() {
            return new PaymentMethodsQuery(language, amount, currency);
        }
    }
}

package pl.doubleByte.przelewy24.facade;

import lombok.ToString;
import lombok.Value;

import java.util.Optional;

@Value
public class BlikCodeChargeData {
    TransactionToken token;
    @ToString.Exclude
    String blikCode;
    BlikAlias alias;
    BlikRecurring recurring;

    private BlikCodeChargeData(TransactionToken token, String blikCode, BlikAlias alias, BlikRecurring recurring) {
        if (token == null) throw new IllegalArgumentException("Transaction token is required");
        if (blikCode == null || !blikCode.matches("\\d{6}")) throw new IllegalArgumentException("BLIK code must have 6 digits");
        this.token = token;
        this.blikCode = blikCode;
        this.alias = alias;
        this.recurring = recurring;
    }

    public Optional<BlikAlias> getAlias() {
        return Optional.ofNullable(alias);
    }

    public Optional<BlikRecurring> getRecurring() {
        return Optional.ofNullable(recurring);
    }

    public static TokenStep builder() {
        return new Builder();
    }

    public interface TokenStep {
        BlikCodeStep token(TransactionToken token);
    }

    public interface BlikCodeStep {
        OptionalStep blikCode(String blikCode);
    }

    public interface OptionalStep {
        AliasedStep alias(BlikAlias alias);

        BlikCodeChargeData build();
    }

    public interface AliasedStep {
        AliasedStep recurring(BlikRecurring recurring);

        BlikCodeChargeData build();
    }

    private static class Builder implements TokenStep, BlikCodeStep, OptionalStep, AliasedStep {
        private TransactionToken token;
        private String blikCode;
        private BlikAlias alias;
        private BlikRecurring recurring;

        @Override
        public BlikCodeStep token(TransactionToken token) {
            this.token = token;
            return this;
        }

        @Override
        public OptionalStep blikCode(String blikCode) {
            this.blikCode = blikCode;
            return this;
        }

        @Override
        public AliasedStep alias(BlikAlias alias) {
            this.alias = alias;
            return this;
        }

        @Override
        public AliasedStep recurring(BlikRecurring recurring) {
            this.recurring = recurring;
            return this;
        }

        @Override
        public BlikCodeChargeData build() {
            return new BlikCodeChargeData(token, blikCode, alias, recurring);
        }
    }
}

package pl.doubleByte.przelewy24.facade;

import lombok.Value;

import java.util.Optional;

@Value
public class BlikAliasChargeData {
    TransactionToken token;
    String alternativeKey;
    BlikAlias aliasOverride;
    BlikRecurring recurring;

    private BlikAliasChargeData(TransactionToken token, String alternativeKey, BlikAlias aliasOverride, BlikRecurring recurring) {
        if (token == null) throw new IllegalArgumentException("Transaction token is required");
        this.token = token;
        this.alternativeKey = alternativeKey;
        this.aliasOverride = aliasOverride;
        this.recurring = recurring;
    }

    public boolean isChargedByAlternativeKey() {
        return alternativeKey != null;
    }

    public Optional<String> getAlternativeKey() {
        return Optional.ofNullable(alternativeKey);
    }

    public Optional<BlikAlias> getAliasOverride() {
        return Optional.ofNullable(aliasOverride);
    }

    public Optional<BlikRecurring> getRecurring() {
        return Optional.ofNullable(recurring);
    }

    public static TokenStep builder() {
        return new Builder();
    }

    public interface TokenStep {
        ChargeTypeStep token(TransactionToken token);
    }

    public interface ChargeTypeStep {
        OptionalStep byAlias();

        OptionalStep byAlternativeKey(String alternativeKey);
    }

    public interface OptionalStep {
        AliasedStep overrideAlias(BlikAlias alias);

        BlikAliasChargeData build();
    }

    public interface AliasedStep {
        AliasedStep recurring(BlikRecurring recurring);

        BlikAliasChargeData build();
    }

    private static class Builder implements TokenStep, ChargeTypeStep, OptionalStep, AliasedStep {
        private TransactionToken token;
        private String alternativeKey;
        private BlikAlias aliasOverride;
        private BlikRecurring recurring;

        @Override
        public ChargeTypeStep token(TransactionToken token) {
            this.token = token;
            return this;
        }

        @Override
        public OptionalStep byAlias() {
            return this;
        }

        @Override
        public OptionalStep byAlternativeKey(String alternativeKey) {
            if (alternativeKey == null || alternativeKey.isBlank()) {
                throw new IllegalArgumentException("Alternative key is required");
            }
            this.alternativeKey = alternativeKey;
            return this;
        }

        @Override
        public AliasedStep overrideAlias(BlikAlias alias) {
            this.aliasOverride = alias;
            return this;
        }

        @Override
        public AliasedStep recurring(BlikRecurring recurring) {
            this.recurring = recurring;
            return this;
        }

        @Override
        public BlikAliasChargeData build() {
            return new BlikAliasChargeData(token, alternativeKey, aliasOverride, recurring);
        }
    }
}

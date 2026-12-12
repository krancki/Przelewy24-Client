package pl.doubleByte.przelewy24.facade;

import lombok.Value;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Optional;

@Value
public class BlikRecurring {
    String type;
    OffsetDateTime expirationDate;
    String frequency;
    BigDecimal totalLimitAmount;
    BigDecimal limitAmount;
    Integer totalLimitCount;
    Boolean availableBanks;

    private BlikRecurring(String type, OffsetDateTime expirationDate, String frequency, BigDecimal totalLimitAmount,
                          BigDecimal limitAmount, Integer totalLimitCount, Boolean availableBanks) {
        if (type == null || type.isBlank()) throw new IllegalArgumentException("Recurring type is required");
        if (expirationDate == null) throw new IllegalArgumentException("Recurring expiration date is required");
        this.type = type;
        this.expirationDate = expirationDate;
        this.frequency = frequency;
        this.totalLimitAmount = totalLimitAmount;
        this.limitAmount = limitAmount;
        this.totalLimitCount = totalLimitCount;
        this.availableBanks = availableBanks;
    }

    public Optional<String> getFrequency() {
        return Optional.ofNullable(frequency);
    }

    public Optional<BigDecimal> getTotalLimitAmount() {
        return Optional.ofNullable(totalLimitAmount);
    }

    public Optional<BigDecimal> getLimitAmount() {
        return Optional.ofNullable(limitAmount);
    }

    public Optional<Integer> getTotalLimitCount() {
        return Optional.ofNullable(totalLimitCount);
    }

    public Optional<Boolean> getAvailableBanks() {
        return Optional.ofNullable(availableBanks);
    }

    public static TypeStep builder() {
        return new Builder();
    }

    public interface TypeStep {
        ExpirationDateStep type(String type);
    }

    public interface ExpirationDateStep {
        OptionalStep expirationDate(OffsetDateTime expirationDate);
    }

    public interface OptionalStep {
        OptionalStep frequency(String frequency);

        OptionalStep totalLimitAmount(BigDecimal totalLimitAmount);

        OptionalStep limitAmount(BigDecimal limitAmount);

        OptionalStep totalLimitCount(Integer totalLimitCount);

        OptionalStep availableBanks(Boolean availableBanks);

        BlikRecurring build();
    }

    private static class Builder implements TypeStep, ExpirationDateStep, OptionalStep {
        private String type;
        private OffsetDateTime expirationDate;
        private String frequency;
        private BigDecimal totalLimitAmount;
        private BigDecimal limitAmount;
        private Integer totalLimitCount;
        private Boolean availableBanks;

        @Override
        public ExpirationDateStep type(String type) {
            this.type = type;
            return this;
        }

        @Override
        public OptionalStep expirationDate(OffsetDateTime expirationDate) {
            this.expirationDate = expirationDate;
            return this;
        }

        @Override
        public OptionalStep frequency(String frequency) {
            this.frequency = frequency;
            return this;
        }

        @Override
        public OptionalStep totalLimitAmount(BigDecimal totalLimitAmount) {
            this.totalLimitAmount = totalLimitAmount;
            return this;
        }

        @Override
        public OptionalStep limitAmount(BigDecimal limitAmount) {
            this.limitAmount = limitAmount;
            return this;
        }

        @Override
        public OptionalStep totalLimitCount(Integer totalLimitCount) {
            this.totalLimitCount = totalLimitCount;
            return this;
        }

        @Override
        public OptionalStep availableBanks(Boolean availableBanks) {
            this.availableBanks = availableBanks;
            return this;
        }

        @Override
        public BlikRecurring build() {
            return new BlikRecurring(type, expirationDate, frequency, totalLimitAmount, limitAmount, totalLimitCount, availableBanks);
        }
    }
}

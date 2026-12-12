package pl.doubleByte.przelewy24.facade;

import lombok.Value;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

@Value
public class TransactionHistoryQuery {
    private static final long MAX_RANGE_IN_DAYS = 31;

    LocalDate dateFrom;
    LocalDate dateTo;
    ReportObjectType type;

    private TransactionHistoryQuery(LocalDate dateFrom, LocalDate dateTo, ReportObjectType type) {
        if (dateFrom == null || dateTo == null) throw new IllegalArgumentException("Date range is required");
        if (dateFrom.isAfter(dateTo)) throw new IllegalArgumentException("Date from must not be after date to");
        if (ChronoUnit.DAYS.between(dateFrom, dateTo) > MAX_RANGE_IN_DAYS) {
            throw new IllegalArgumentException("Date range must not exceed " + MAX_RANGE_IN_DAYS + " days");
        }
        this.dateFrom = dateFrom;
        this.dateTo = dateTo;
        this.type = type;
    }

    public Optional<ReportObjectType> getType() {
        return Optional.ofNullable(type);
    }

    public static DateFromStep builder() {
        return new Builder();
    }

    public interface DateFromStep {
        DateToStep dateFrom(LocalDate dateFrom);
    }

    public interface DateToStep {
        OptionalStep dateTo(LocalDate dateTo);
    }

    public interface OptionalStep {
        OptionalStep type(ReportObjectType type);

        TransactionHistoryQuery build();
    }

    private static class Builder implements DateFromStep, DateToStep, OptionalStep {
        private LocalDate dateFrom;
        private LocalDate dateTo;
        private ReportObjectType type;

        @Override
        public DateToStep dateFrom(LocalDate dateFrom) {
            this.dateFrom = dateFrom;
            return this;
        }

        @Override
        public OptionalStep dateTo(LocalDate dateTo) {
            this.dateTo = dateTo;
            return this;
        }

        @Override
        public OptionalStep type(ReportObjectType type) {
            this.type = type;
            return this;
        }

        @Override
        public TransactionHistoryQuery build() {
            return new TransactionHistoryQuery(dateFrom, dateTo, type);
        }
    }
}

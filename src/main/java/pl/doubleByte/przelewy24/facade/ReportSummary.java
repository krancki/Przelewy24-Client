package pl.doubleByte.przelewy24.facade;

import java.math.BigDecimal;
import java.util.List;

public record ReportSummary(String type, BigDecimal amount, String currency, List<Detail> details) {

    public record Detail(
            String dateIn,
            String dateOut,
            long batchId,
            BigDecimal commission,
            BigDecimal charge,
            BigDecimal refund
    ) {
    }
}

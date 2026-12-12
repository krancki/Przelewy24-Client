package pl.doubleByte.przelewy24.facade;

import java.util.List;
import java.util.Optional;

public record TransactionHistoryPage(
        List<ReportSummary> summaries,
        List<ReportPageInformation> pageInformation,
        ReportPageToken nextPageToken
) {

    public Optional<ReportPageToken> getNextPageToken() {
        return Optional.ofNullable(nextPageToken);
    }
}

package pl.doubleByte.przelewy24.facade;

import java.util.List;
import java.util.Map;
import java.util.Optional;

public record BatchDetailsPage(
        List<BatchDetails> batches,
        ReportPageInformation pageInformation,
        ReportPageToken nextPageToken
) {

    public Optional<ReportPageToken> getNextPageToken() {
        return Optional.ofNullable(nextPageToken);
    }

    public record BatchDetails(
            ReportSummary overall,
            List<Map<String, Object>> transactions,
            List<Map<String, Object>> refunds
    ) {
    }
}

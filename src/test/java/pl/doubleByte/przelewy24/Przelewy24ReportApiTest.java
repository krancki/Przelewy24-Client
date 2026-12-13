package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.facade.*;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class Przelewy24ReportApiTest extends Przelewy24ApiTestBase {

    @Test
    void shouldReturnTransactionHistoryWithNextPageToken() {
        // given
        stubber.shouldReturnTransactionHistory();

        // when
        TransactionHistoryPage page = client.getTransactionHistory(TransactionHistoryQuery.builder()
                .dateFrom(LocalDate.of(2026, 12, 1))
                .dateTo(LocalDate.of(2026, 12, 12))
                .type(ReportObjectType.TRANSACTION)
                .build());

        // then
        assertThat(page.getNextPageToken()).contains(ReportPageToken.of("next-page"));
        assertThat(page.summaries()).singleElement().satisfies(summary -> {
            assertThat(summary.amount()).isEqualByComparingTo("12.34");
            assertThat(summary.details()).singleElement()
                    .satisfies(detail -> assertThat(detail.commission()).isEqualByComparingTo("0.25"));
        });
        assertThat(stubber.lastRequestTo("/api/v1/report/history?dateFrom=20261201&dateTo=20261212&type=transaction")).isNotNull();
    }

    @Test
    void shouldReturnLastTransactionHistoryPageWithoutNextToken() {
        // given
        stubber.shouldReturnLastTransactionHistoryPage();

        // when
        TransactionHistoryPage page = client.getTransactionHistory(ReportPageToken.of("next-page"));

        // then
        assertThat(page.getNextPageToken()).isEmpty();
        assertThat(page.summaries()).isEmpty();
    }

    @Test
    void shouldReturnBatchDetails() {
        // given
        stubber.shouldReturnBatchDetails();

        // when
        BatchDetailsPage page = client.getBatchDetails(BatchId.of(555));

        // then
        assertThat(page.getNextPageToken()).isEmpty();
        assertThat(page.batches()).singleElement().satisfies(batch -> {
            assertThat(batch.overall().amount()).isEqualByComparingTo("12.34");
            assertThat(batch.transactions()).hasSize(1);
        });
        assertThat(stubber.lastRequestTo("/api/v1/report/batch/details?batch=555")).isNotNull();
    }
}

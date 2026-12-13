package pl.doubleByte.przelewy24;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import pl.doubleByte.przelewy24.facade.BatchDetailsPage;
import pl.doubleByte.przelewy24.facade.BatchId;
import pl.doubleByte.przelewy24.facade.Przelewy24ReportApi;
import pl.doubleByte.przelewy24.facade.ReportPageInformation;
import pl.doubleByte.przelewy24.facade.ReportPageToken;
import pl.doubleByte.przelewy24.facade.ReportSummary;
import pl.doubleByte.przelewy24.facade.TransactionHistoryPage;
import pl.doubleByte.przelewy24.facade.TransactionHistoryQuery;

import java.net.http.HttpResponse;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;

import static pl.doubleByte.przelewy24.Przelewy24ResponseValues.orEmpty;
import static pl.doubleByte.przelewy24.Przelewy24ResponseValues.orZero;
import static pl.doubleByte.przelewy24.Przelewy24ResponseValues.toMajorUnits;

class Przelewy24ReportClient implements Przelewy24ReportApi {

    private static final String HISTORY_ENDPOINT = "/api/v1/report/history";
    private static final String BATCH_DETAILS_ENDPOINT = "/api/v1/report/batch/details";
    private static final DateTimeFormatter REPORT_DATE_FORMAT = DateTimeFormatter.BASIC_ISO_DATE;

    private final Przelewy24HttpTransport transport;

    Przelewy24ReportClient(Przelewy24HttpTransport transport) {
        this.transport = transport;
    }

    @Override
    public TransactionHistoryPage getTransactionHistory(TransactionHistoryQuery query) {
        StringJoiner parameters = new StringJoiner("&", "?", "");
        parameters.add("dateFrom=" + query.getDateFrom().format(REPORT_DATE_FORMAT));
        parameters.add("dateTo=" + query.getDateTo().format(REPORT_DATE_FORMAT));
        query.getType().ifPresent(type -> parameters.add("type=" + type.code()));
        return getTransactionHistoryPage(HISTORY_ENDPOINT + parameters);
    }

    @Override
    public TransactionHistoryPage getTransactionHistory(ReportPageToken nextPageToken) {
        return getTransactionHistoryPage(HISTORY_ENDPOINT + "/" + Przelewy24HttpTransport.encode(nextPageToken.getValue()));
    }

    @Override
    public BatchDetailsPage getBatchDetails(BatchId batchId) {
        return getBatchDetailsPage(BATCH_DETAILS_ENDPOINT + "?batch=" + batchId.getValue());
    }

    @Override
    public BatchDetailsPage getBatchDetails(ReportPageToken nextPageToken) {
        return getBatchDetailsPage(BATCH_DETAILS_ENDPOINT + "/" + Przelewy24HttpTransport.encode(nextPageToken.getValue()));
    }

    private TransactionHistoryPage getTransactionHistoryPage(String path) {
        String operation = "transaction history report";
        HttpResponse<String> response = transport.get(operation, path);
        transport.requireSuccess(operation, response, Przelewy24ServiceAvailability.ENABLED_ON_REQUEST);
        TransactionHistoryResponse history = transport.read(operation, response, TransactionHistoryResponse.class);
        return new TransactionHistoryPage(
                orEmpty(history.data()).stream().map(ReportSummaryData::toReportSummary).toList(),
                orEmpty(history.pageInformation()),
                toPageToken(history.token())
        );
    }

    private BatchDetailsPage getBatchDetailsPage(String path) {
        String operation = "batch details report";
        HttpResponse<String> response = transport.get(operation, path);
        transport.requireSuccess(operation, response, Przelewy24ServiceAvailability.ENABLED_ON_REQUEST);
        BatchDetailsResponse details = transport.read(operation, response, BatchDetailsResponse.class);
        return new BatchDetailsPage(
                orEmpty(details.data()).stream().map(BatchDetailsData::toBatchDetails).toList(),
                details.pageInformation(),
                toPageToken(details.token())
        );
    }

    private static ReportPageToken toPageToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        return ReportPageToken.of(token);
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record TransactionHistoryResponse(List<ReportSummaryData> data, String token, List<ReportPageInformation> pageInformation) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BatchDetailsResponse(List<BatchDetailsData> data, String token, ReportPageInformation pageInformation) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BatchDetailsData(ReportSummaryData overall, List<Map<String, Object>> transactions, List<Map<String, Object>> refunds) {

        BatchDetailsPage.BatchDetails toBatchDetails() {
            return new BatchDetailsPage.BatchDetails(
                    overall == null ? null : overall.toReportSummary(),
                    orEmpty(transactions),
                    orEmpty(refunds)
            );
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ReportSummaryData(String type, Long amount, String currency, List<ReportSummaryDetailData> details) {

        ReportSummary toReportSummary() {
            return new ReportSummary(type, toMajorUnits(amount), currency,
                    orEmpty(details).stream().map(ReportSummaryDetailData::toDetail).toList());
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record ReportSummaryDetailData(String dateIn, String dateOut, Long batchId, Long commision, Long charge, Long refund) {

        ReportSummary.Detail toDetail() {
            return new ReportSummary.Detail(dateIn, dateOut, orZero(batchId), toMajorUnits(commision), toMajorUnits(charge), toMajorUnits(refund));
        }
    }
}

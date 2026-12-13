package pl.doubleByte.przelewy24.facade;

public interface Przelewy24ReportApi {

    TransactionHistoryPage getTransactionHistory(TransactionHistoryQuery query);

    TransactionHistoryPage getTransactionHistory(ReportPageToken nextPageToken);

    BatchDetailsPage getBatchDetails(BatchId batchId);

    BatchDetailsPage getBatchDetails(ReportPageToken nextPageToken);
}

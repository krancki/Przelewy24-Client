package pl.doubleByte.przelewy24.facade;

public enum ReportObjectType {
    BATCH, TRANSACTION, REFUND;

    public String code() {
        return switch (this) {
            case BATCH -> "batch";
            case TRANSACTION -> "transaction";
            case REFUND -> "refund";
        };
    }
}

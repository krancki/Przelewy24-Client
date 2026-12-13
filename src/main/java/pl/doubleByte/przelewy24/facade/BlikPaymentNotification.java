package pl.doubleByte.przelewy24.facade;

public record BlikPaymentNotification(Data data) {

    public record Data(Long orderId, String sessionId, Integer method, Result result, String sign) {
    }

    public record Result(String error, String message, String status, String trxRef) {
    }
}

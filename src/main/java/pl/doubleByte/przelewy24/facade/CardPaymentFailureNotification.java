package pl.doubleByte.przelewy24.facade;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CardPaymentFailureNotification(
        int amount,
        @JsonProperty("3ds") boolean threeDs,
        int method,
        long orderId,
        String sessionId,
        String errorCode,
        String errorMessage,
        String sign
) {
}

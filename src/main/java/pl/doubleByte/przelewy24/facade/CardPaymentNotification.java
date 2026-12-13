package pl.doubleByte.przelewy24.facade;

import com.fasterxml.jackson.annotation.JsonProperty;

public record CardPaymentNotification(
        int amount,
        @JsonProperty("3ds") boolean threeDs,
        int method,
        String refId,
        long orderId,
        String sessionId,
        int bin,
        String maskedCCNumber,
        String ccExp,
        String hash,
        String cardCountry,
        int risk,
        boolean liabilityshift,
        String sign
) {

    @Override
    public String toString() {
        return "CardPaymentNotification[amount=" + amount + ", threeDs=" + threeDs + ", method=" + method
                + ", orderId=" + orderId + ", sessionId=" + sessionId + ", bin=" + bin + ", maskedCCNumber=" + maskedCCNumber
                + ", ccExp=" + ccExp + ", cardCountry=" + cardCountry + ", risk=" + risk + ", liabilityshift=" + liabilityshift + "]";
    }
}

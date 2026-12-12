package pl.doubleByte.przelewy24.facade;

import java.util.Optional;

public record CardChargeResult(OrderId orderId, String redirectUrl) {

    public static CardChargeResult completed(OrderId orderId) {
        return new CardChargeResult(orderId, null);
    }

    public static CardChargeResult requires3ds(OrderId orderId, String redirectUrl) {
        return new CardChargeResult(orderId, redirectUrl);
    }

    public boolean isRedirectTo3dsRequired() {
        return redirectUrl != null;
    }

    public Optional<String> getRedirectUrl() {
        return Optional.ofNullable(redirectUrl);
    }
}

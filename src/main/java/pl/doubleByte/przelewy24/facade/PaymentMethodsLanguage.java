package pl.doubleByte.przelewy24.facade;

public enum PaymentMethodsLanguage {
    PL, EN;

    public String code() {
        return switch (this) {
            case PL -> "pl";
            case EN -> "en";
        };
    }
}

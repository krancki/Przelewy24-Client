package pl.doubleByte.przelewy24.facade;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.Value;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Value
public class BlikAlias {
    String value;
    String label;

    public static BlikAlias of(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("BLIK alias value is required");
        }
        if (label == null || label.length() < 5 || label.length() > 35) {
            throw new IllegalArgumentException("BLIK alias label must have 5-35 characters");
        }
        return new BlikAlias(value, label);
    }
}

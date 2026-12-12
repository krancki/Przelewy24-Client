package pl.doubleByte.przelewy24.facade;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.Value;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Value
public class TransactionToken {
    String value;

    public static TransactionToken of(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Transaction token is required");
        }
        return new TransactionToken(value);
    }
}

package pl.doubleByte.przelewy24.facade;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.Value;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Value
public class ReportPageToken {
    String value;

    public static ReportPageToken of(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Report page token is required");
        }
        return new ReportPageToken(value);
    }
}

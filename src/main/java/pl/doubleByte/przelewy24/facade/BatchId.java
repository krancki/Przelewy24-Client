package pl.doubleByte.przelewy24.facade;

import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.Value;

@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
@Value
public class BatchId {
    long value;

    public static BatchId of(long value) {
        return new BatchId(value);
    }
}

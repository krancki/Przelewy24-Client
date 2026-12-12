package pl.doubleByte.przelewy24.facade;

import lombok.Value;

@Value
public class OrderId {
    Long value;

    public static OrderId of(long value) {
        return new OrderId(value);
    }
}

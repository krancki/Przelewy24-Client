package pl.doubleByte.przelewy24.facade;

import java.util.List;

public record PaymentMethods(List<PaymentMethodInfo> methods, List<Object> agreements) {
}

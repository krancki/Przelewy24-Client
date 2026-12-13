package pl.doubleByte.przelewy24.facade;

public interface Przelewy24PaymentMethodsApi {

    PaymentMethods getPaymentMethods(PaymentMethodsQuery query);
}

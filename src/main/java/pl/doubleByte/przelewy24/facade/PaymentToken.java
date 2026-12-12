package pl.doubleByte.przelewy24.facade;

import lombok.Value;

@Value
public class PaymentToken {
    String token;
    String redirectUrl;

    public TransactionToken toTransactionToken() {
        return TransactionToken.of(token);
    }
}

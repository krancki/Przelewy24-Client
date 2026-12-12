package pl.doubleByte.przelewy24;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
record Przelewy24BlikChargeByCodeBody(
        String token,
        String blikCode,
        String aliasValue,
        String aliasLabel,
        Przelewy24RecurringBody recurring
) {

    @Override
    public String toString() {
        return "Przelewy24BlikChargeByCodeBody[token=" + token + "]";
    }
}

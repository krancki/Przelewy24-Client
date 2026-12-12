package pl.doubleByte.przelewy24;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
record Przelewy24BlikChargeByAliasBody(
        String token,
        String type,
        String alternativeKey,
        String aliasValue,
        String aliasLabel,
        Przelewy24RecurringBody recurring
) {
}

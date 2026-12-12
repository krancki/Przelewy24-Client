package pl.doubleByte.przelewy24;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
record Przelewy24RecurringBody(
        String type,
        String expirationDate,
        String frequency,
        Integer totalLimitAmount,
        Integer limitAmount,
        Integer totalLimitCount,
        Boolean availableBanks
) {
}

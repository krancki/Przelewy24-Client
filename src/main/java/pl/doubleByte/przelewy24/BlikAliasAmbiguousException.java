package pl.doubleByte.przelewy24;

import pl.doubleByte.przelewy24.facade.BlikAlternativeKey;

import java.util.List;

public class BlikAliasAmbiguousException extends Przelewy24ApiException {

    public static final int ERROR_CODE = 51;

    private final List<BlikAlternativeKey> alternativeKeys;

    BlikAliasAmbiguousException(String errorMessage, List<BlikAlternativeKey> alternativeKeys) {
        super("BLIK alias is ambiguous, charge again with one of the alternative keys", 409, errorMessage, null);
        this.alternativeKeys = List.copyOf(alternativeKeys);
    }

    public List<BlikAlternativeKey> getAlternativeKeys() {
        return alternativeKeys;
    }
}

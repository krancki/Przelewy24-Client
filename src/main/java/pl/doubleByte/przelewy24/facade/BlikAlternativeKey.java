package pl.doubleByte.przelewy24.facade;

import java.util.Map;
import java.util.Optional;

public record BlikAlternativeKey(String key, String label, Map<String, Object> rawData) {

    public Optional<String> getLabel() {
        return Optional.ofNullable(label);
    }
}

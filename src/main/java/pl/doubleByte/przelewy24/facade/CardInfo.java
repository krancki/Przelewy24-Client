package pl.doubleByte.przelewy24.facade;

public record CardInfo(
        String refId,
        Integer bin,
        String mask,
        String cardType,
        String cardDate,
        String hash
) {
}

package pl.doubleByte.przelewy24.facade;

public record CardInfo(
        String refId,
        Integer bin,
        String mask,
        String cardType,
        String cardDate,
        String hash
) {

    @Override
    public String toString() {
        return "CardInfo[bin=" + bin + ", mask=" + mask + ", cardType=" + cardType + ", cardDate=" + cardDate + "]";
    }
}

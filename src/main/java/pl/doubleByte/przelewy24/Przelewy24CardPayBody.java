package pl.doubleByte.przelewy24;

record Przelewy24CardPayBody(
        String transactionToken,
        String cardNumber,
        String cardDate,
        String cvv,
        String clientName
) {

    @Override
    public String toString() {
        return "Przelewy24CardPayBody[transactionToken=" + transactionToken + "]";
    }
}

package pl.doubleByte.przelewy24.facade;

public record BlikAliasUpdateNotification(String email, String value, String type, String status) {

    @Override
    public String toString() {
        return "BlikAliasUpdateNotification[type=" + type + ", status=" + status + "]";
    }

    public boolean isOneClickAlias() {
        return "UID".equals(type);
    }

    public boolean isRecurringAlias() {
        return "PAYID".equals(type);
    }

    public boolean isRegistered() {
        return "REGISTERED".equals(status);
    }
}

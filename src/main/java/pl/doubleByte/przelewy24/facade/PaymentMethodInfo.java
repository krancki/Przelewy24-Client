package pl.doubleByte.przelewy24.facade;

public record PaymentMethodInfo(
        int id,
        String name,
        String group,
        String subgroup,
        boolean active,
        String imgUrl,
        String mobileImgUrl,
        boolean mobile,
        AvailabilityHours availabilityHours
) {

    public record AvailabilityHours(String mondayToFriday, String saturday, String sunday) {
    }
}

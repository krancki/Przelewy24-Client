package pl.doubleByte.przelewy24;

import java.util.List;

public final class Przelewy24NotificationSource {

    private static final List<String> TRUSTED_RANGES = List.of(
            "5.252.202.255/32",
            "5.252.202.254/32",
            "20.215.81.124/32",
            "193.178.213.0/24",
            "91.220.177.0/24",
            "20.215.183.48/28",
            "134.112.88.8/29"
    );

    private Przelewy24NotificationSource() {
    }

    public static List<String> trustedRanges() {
        return TRUSTED_RANGES;
    }

    public static boolean isTrustedAddress(String ipAddress) {
        Long address = parseIpv4(ipAddress);
        if (address == null) {
            return false;
        }
        return TRUSTED_RANGES.stream().anyMatch(range -> isInRange(address, range));
    }

    private static boolean isInRange(long address, String range) {
        String[] parts = range.split("/");
        long network = parseIpv4(parts[0]);
        int prefixLength = Integer.parseInt(parts[1]);
        long mask = prefixLength == 0 ? 0 : (0xFFFFFFFFL << (32 - prefixLength)) & 0xFFFFFFFFL;
        return (address & mask) == (network & mask);
    }

    private static Long parseIpv4(String value) {
        if (value == null) {
            return null;
        }
        String[] octets = value.trim().split("\\.", -1);
        if (octets.length != 4) {
            return null;
        }
        long result = 0;
        for (String octet : octets) {
            if (octet.isEmpty() || octet.length() > 3 || !octet.chars().allMatch(Character::isDigit)) {
                return null;
            }
            int number = Integer.parseInt(octet);
            if (number > 255) {
                return null;
            }
            result = (result << 8) | number;
        }
        return result;
    }
}

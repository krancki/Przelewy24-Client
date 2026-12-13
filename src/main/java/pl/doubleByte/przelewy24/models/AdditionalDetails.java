package pl.doubleByte.przelewy24.models;

import lombok.Value;

import java.util.Optional;

@Value
public class AdditionalDetails {
    Shipping shipping;
    PSU psu;

    public AdditionalDetails(Shipping shipping, PSU psu) {
        if (shipping == null && psu == null) {
            throw new IllegalArgumentException("Additional details require shipping or PSU");
        }
        this.shipping = shipping;
        this.psu = psu;
    }

    public static AdditionalDetails ofPsu(PSU psu) {
        return new AdditionalDetails(null, psu);
    }

    public static AdditionalDetails ofShipping(Shipping shipping) {
        return new AdditionalDetails(shipping, null);
    }

    public Optional<Shipping> findShipping() {
        return Optional.ofNullable(shipping);
    }

    public Optional<PSU> findPsu() {
        return Optional.ofNullable(psu);
    }

    @Value
    public static class PSU {
        String IP;
        String userAgent;

        public PSU(String IP, String userAgent) {
            if (IP == null || IP.isBlank()) throw new IllegalArgumentException("Customer IP is required");
            if (userAgent == null || userAgent.isBlank()) throw new IllegalArgumentException("Customer user agent is required");
            this.IP = IP;
            this.userAgent = userAgent;
        }
    }
}

package pl.doubleByte.przelewy24;

import pl.doubleByte.przelewy24.models.MerchantDetails;
import pl.doubleByte.przelewy24.models.MerchantId;
import pl.doubleByte.przelewy24.models.PosId;

final class SamplePrzelewy24Properties {

    static final int MERCHANT_ID = 11111;
    static final int POS_ID = 22222;
    static final String CRC = "crc-key";
    static final String REPORTS_KEY = "reports-key";
    static final String RETURN_URL = "https://shop.example.com/return";
    static final String STATUS_URL = "https://shop.example.com/p24/status";
    static final String REFUND_STATUS_URL = "https://shop.example.com/p24/refund";

    private SamplePrzelewy24Properties() {
    }

    static Przelewy24Properties sample() {
        return withApiUrl("https://sandbox.przelewy24.pl");
    }

    static Przelewy24Properties withApiUrl(String apiUrl) {
        return new Przelewy24Properties(
                CRC,
                REPORTS_KEY,
                apiUrl,
                MerchantDetails.builder()
                        .merchantId(new MerchantId(MERCHANT_ID))
                        .posId(new PosId(POS_ID))
                        .build(),
                RETURN_URL,
                STATUS_URL,
                REFUND_STATUS_URL
        );
    }
}

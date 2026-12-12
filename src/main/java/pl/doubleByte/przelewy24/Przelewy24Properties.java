package pl.doubleByte.przelewy24;
import lombok.ToString;
import lombok.Value;
import pl.doubleByte.przelewy24.models.MerchantDetails;

import java.util.Optional;

@Value
public class Przelewy24Properties {

    @ToString.Exclude
    String crc;
    @ToString.Exclude
    String reportsKey;
    String payment24Url;
    MerchantDetails merchantDetails;
    String redirectUserToUrlAfterPayment;
    String urlToUpdatePaymentStatus;
    String urlToUpdateRefundStatus;


    public Optional<String> getUrlToUpdatePaymentStatus() {
        return Optional.ofNullable(urlToUpdatePaymentStatus);
    }
}

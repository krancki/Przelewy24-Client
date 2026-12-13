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
    String urlCardPaymentNotification;

    public Przelewy24Properties(
            String crc,
            String reportsKey,
            String payment24Url,
            MerchantDetails merchantDetails,
            String redirectUserToUrlAfterPayment,
            String urlToUpdatePaymentStatus,
            String urlToUpdateRefundStatus
    ) {
        this(crc, reportsKey, payment24Url, merchantDetails, redirectUserToUrlAfterPayment,
                urlToUpdatePaymentStatus, urlToUpdateRefundStatus, null);
    }

    public Przelewy24Properties(
            String crc,
            String reportsKey,
            String payment24Url,
            MerchantDetails merchantDetails,
            String redirectUserToUrlAfterPayment,
            String urlToUpdatePaymentStatus,
            String urlToUpdateRefundStatus,
            String urlCardPaymentNotification
    ) {
        this.crc = crc;
        this.reportsKey = reportsKey;
        this.payment24Url = payment24Url;
        this.merchantDetails = merchantDetails;
        this.redirectUserToUrlAfterPayment = redirectUserToUrlAfterPayment;
        this.urlToUpdatePaymentStatus = urlToUpdatePaymentStatus;
        this.urlToUpdateRefundStatus = urlToUpdateRefundStatus;
        this.urlCardPaymentNotification = urlCardPaymentNotification;
    }

    public Optional<String> getUrlToUpdatePaymentStatus() {
        return Optional.ofNullable(urlToUpdatePaymentStatus);
    }

    public Optional<String> getUrlCardPaymentNotification() {
        return Optional.ofNullable(urlCardPaymentNotification);
    }
}

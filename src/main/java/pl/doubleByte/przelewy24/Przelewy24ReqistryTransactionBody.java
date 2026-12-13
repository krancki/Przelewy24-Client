package pl.doubleByte.przelewy24;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Builder(toBuilder = true)
record Przelewy24ReqistryTransactionBody(
    String merchantId,   //Required
    String posId,   //Required
    String sessionId,   //Required
    String amount,   //Required
    String currency,   //Required
    String description,   //Required
    String email,   //Required


    String client,
    String address,
    String zip,
    String city,

    String country,  //Required

    String phone,

    String language,  //Required

    Integer method,

    String urlReturn,  //Required

    String urlStatus,
    String urlCardPaymentNotification,
    Integer timeLimit,
    Integer channel,
    Boolean waitForResult,
    Boolean regulationAccept,

    Integer shipping,
    String transferLabel,
    Integer mobileLib,
    String sdkVersion,
    String sign,   //Required
    String encoding,
    String methodRefId,
    List<CartItem> cart,
    Additional additional,
    SplitPayment splitPaymentDetails
) {

    record SplitPayment(int vatAmount, String invoiceNumber, String nip, String iban) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Builder
    record CartItem(
        String sellerId,
        String sellerCategory,
        String name,
        String description,
        Integer quantity,
        Integer price,
        String number
    ) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @Builder
    record Additional(
        Shipping shipping,
        PSU PSU
    ) {
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Builder
        record Shipping(
            Integer type,
            String address,
            String zip,
            String city,
            String country
        ) {}
        @JsonInclude(JsonInclude.Include.NON_NULL)
        @Builder
        record PSU(
            String IP,
            String userAgent
        ) {}
    }
}

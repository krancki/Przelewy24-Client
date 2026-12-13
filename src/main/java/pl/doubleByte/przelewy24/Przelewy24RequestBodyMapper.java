package pl.doubleByte.przelewy24;

import pl.doubleByte.przelewy24.facade.BlikAlias;
import pl.doubleByte.przelewy24.facade.BlikAliasChargeData;
import pl.doubleByte.przelewy24.facade.BlikCodeChargeData;
import pl.doubleByte.przelewy24.facade.BlikRecurring;
import pl.doubleByte.przelewy24.facade.CardPaymentData;
import pl.doubleByte.przelewy24.facade.RefundPaymentData;
import pl.doubleByte.przelewy24.facade.RegistryTransferData;
import pl.doubleByte.przelewy24.facade.SplitPaymentDetails;
import pl.doubleByte.przelewy24.facade.SplitPaymentTransferData;
import pl.doubleByte.przelewy24.facade.VerificationData;
import pl.doubleByte.przelewy24.models.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

class Przelewy24RequestBodyMapper {

    private final Przelewy24CheckSumCalculator checkSumCalculator;

    public Przelewy24RequestBodyMapper(Przelewy24CheckSumCalculator checkSumCalculator) {
        this.checkSumCalculator = checkSumCalculator;
    }

    public Przelewy24ReqistryTransactionBody prepareRegistryTransaction(RegistryTransferData data, Przelewy24Properties properties) {
        CustomerDetails customer = data.getCustomerDetails();
        PaymentDetails payment = data.getPaymentDetails();
        MerchantDetails merchant = properties.getMerchantDetails();

        Optional<AdditionalDetails> additionalDetails = data.getAdditionalDetails();

        String sessionId = data.getPurchaseId().getValue();
        int merchantId = merchant.getMerchantId().getValue();
        int posId = merchant.getPosId().getValue();
        int amount = Przelewy24AmountConverter.toPositiveMinorUnits(payment.getPrice());

        String sign = checkSumCalculator.calculateCheckSumForRegistryTransaction(
                sessionId,
                amount,
                payment.getCurrency()
        );

        return Przelewy24ReqistryTransactionBody.builder()
                .merchantId(String.valueOf(merchantId))
                .posId(String.valueOf(posId))
                .sessionId(sessionId)
                .amount(String.valueOf(amount))
                .currency(payment.getCurrency())
                .description(payment.getTransactionDescription())
                .email(customer.getEmail())

                .client(customer.getNameAndSurname().orElse(null))
                .address(customer.getAddress().orElse(null))
                .zip(customer.getZipCode().orElse(null))
                .city(customer.getCity().orElse(null))

                .country(customer.getCountry())
                .phone(customer.getPhone().orElse(null))
                .language(customer.getLang())
                .method(resolvePaymentMethod(payment))

                .urlReturn(appendSessionIdToUrl(properties.getRedirectUserToUrlAfterPayment(), sessionId))
                .urlStatus(properties.getUrlToUpdatePaymentStatus().orElse(null))
                .urlCardPaymentNotification(properties.getUrlCardPaymentNotification().orElse(null))

                .timeLimit(payment.getTransactionTimeLimit().orElse(null))
                .channel(payment.getPaymentType().orElse(null))
                .waitForResult(payment.isWaitForResult())
                .regulationAccept(payment.getRegulationAccept().orElse(false))

                .shipping(payment.getShippingCost().map(Przelewy24AmountConverter::toNonNegativeMinorUnits).orElse(null))
                .transferLabel(payment.getTransferLabel().or(merchant::getTransferLabel).orElse(null))
                .mobileLib(merchant.getMobileLib().orElse(null))
                .sdkVersion(merchant.getSdkVersion().orElse(null))
                .sign(sign)
                .encoding(merchant.getEncoding().orElse(null))
                .methodRefId(payment.getMethodRefId().or(merchant::getMethodRefId).orElse(null))
                .cart(data.getCartItems().isPresent() ? data.getCartItems().get().stream().map(this::mapCart).toList() : null)
                .additional(additionalDetails.map(this::prepareAdditional).orElse(null))
                .build();
    }

    private Przelewy24ReqistryTransactionBody.Additional prepareAdditional(AdditionalDetails additionalDetails) {
        return Przelewy24ReqistryTransactionBody.Additional.builder()
                .shipping(additionalDetails.findShipping().map(Przelewy24RequestBodyMapper::mapShipping).orElse(null))
                .PSU(additionalDetails.findPsu().map(Przelewy24RequestBodyMapper::mapPsu).orElse(null))
                .build();
    }

    private static Przelewy24ReqistryTransactionBody.Additional.Shipping mapShipping(Shipping shipping) {
        return Przelewy24ReqistryTransactionBody.Additional.Shipping.builder()
                .type(mapShippingType(shipping.getType()))
                .address(shipping.getAddress())
                .zip(shipping.getZip())
                .city(shipping.getCity())
                .country(shipping.getCountry())
                .build();
    }

    private static Przelewy24ReqistryTransactionBody.Additional.PSU mapPsu(AdditionalDetails.PSU psu) {
        return Przelewy24ReqistryTransactionBody.Additional.PSU.builder()
                .IP(psu.getIP())
                .userAgent(psu.getUserAgent())
                .build();
    }

    private static Integer mapShippingType(ShippingType shippingType) {
        return switch (shippingType) {
            case DELIVERY_MAN -> 0;
            case DELIVERY_TO_POINT -> 1;
            case PARCEL_LOCKER -> 2;
            case PACKAGE_IN_THE_STORE -> 3;
        };
    }

    private Przelewy24ReqistryTransactionBody.CartItem mapCart(CartItem it) {
        return Przelewy24ReqistryTransactionBody.CartItem.builder()
                .sellerId(it.getSellerId())
                .sellerCategory(it.getSellerCategory())
                .name(it.getName().orElse(null))
                .description(it.getDescription().orElse(null))
                .quantity(it.getQuantity().orElse(null))
                .price(it.getPrice().orElse(null))
                .number(it.getNumber().orElse(null))
                .build();
    }


    private Integer resolvePaymentMethod(PaymentDetails payment) {
        if (payment.getMethodId().isPresent()) {
            return payment.getMethodId().get();
        }
        return payment.getMethod().map(this::getPaymentMethod).orElse(null);
    }

    public int getPaymentMethod(PaymentMethod paymentMethod) {
        return switch (paymentMethod) {
            case PRZELEWY_24 -> 0;
            case BLIK -> 154;
            case PEKAO_S_A -> 65;
            case BANK_MILLENNIUM -> 85;
            case PKO_BP -> 31;
            case BZ_WBK -> 20;
            case ING_BANK_SLASKI -> 112;
            case ALIOR_BANK -> 88;
        };
    }

    private String appendSessionIdToUrl(String url, String sessionId) {
        if (url == null || sessionId == null) {
            return url;
        }

        String separator = url.contains("?") ? "&" : "?";
        return url + separator + "purchaseId=" + URLEncoder.encode(sessionId, StandardCharsets.UTF_8);
    }

    public Przelewy24VerifyPaymentBody preparePaymentVerificationBody(VerificationData verificationData, Przelewy24Properties przelewy24Properties) {

        MerchantDetails merchantDetails = przelewy24Properties.getMerchantDetails();

        String sessionId = verificationData.getPurchaseId();

        int merchantId = merchantDetails.getMerchantId().getValue();
        int posId = merchantDetails.getPosId().getValue();
        int amount = Przelewy24AmountConverter.toPositiveMinorUnits(verificationData.getPrice());
        String sign = checkSumCalculator.calculateCheckSumForVerifyTransaction(
                sessionId,
                verificationData.getOrderId(),
                amount,
                verificationData.getCurrency()
        );

        return new Przelewy24VerifyPaymentBody(
                merchantId,
                posId,
                sessionId,
                amount,
                verificationData.getCurrency(),
                verificationData.getOrderId(),
                sign
        );
    }

    public Przelewy24RefundPaymentBody prepareRefundVerificationBody(RefundPaymentData verificationData, Przelewy24Properties przelewy24Properties) {

        return new Przelewy24RefundPaymentBody(
                verificationData.getRequestId().getValue().toString(),
                verificationData.getRefunds().stream()
                        .map(it -> new Przelewy24RefundPaymentBody.RefundsEntry(
                                it.getOrderId().getValue().toString(),
                                it.getPaymentPurchaseId().getValue(),
                                Przelewy24AmountConverter.toPositiveMinorUnits(it.getRefundAmount()),
                                it.getDescription()))
                        .toList(),
                verificationData.getRefundId().getValue().toString().replace("-", ""),
                przelewy24Properties.getUrlToUpdateRefundStatus()
        );
    }

    public Przelewy24ReqistryTransactionBody prepareSplitPaymentTransaction(SplitPaymentTransferData data, Przelewy24Properties properties) {
        SplitPaymentDetails details = data.getSplitPaymentDetails();
        if (details == null) {
            throw new IllegalArgumentException("Split payment details are required");
        }
        Przelewy24ReqistryTransactionBody body = prepareRegistryTransaction(data.toRegistryTransferData(), properties);
        return body.toBuilder()
                .waitForResult(null)
                .regulationAccept(null)
                .mobileLib(null)
                .additional(null)
                .urlCardPaymentNotification(null)
                .splitPaymentDetails(new Przelewy24ReqistryTransactionBody.SplitPayment(
                        Przelewy24AmountConverter.toNonNegativeMinorUnits(details.getVatAmount()),
                        details.getInvoiceNumber(),
                        details.getNip(),
                        details.getIban()))
                .build();
    }

    public Przelewy24CardPayBody prepareCardPayBody(CardPaymentData data) {
        return new Przelewy24CardPayBody(
                data.getTransactionToken().getValue(),
                data.getCardNumber(),
                formatCardDate(data.getExpiryDate()),
                data.getCvv(),
                data.getCardHolderName()
        );
    }

    public Przelewy24BlikChargeByCodeBody prepareBlikChargeByCodeBody(BlikCodeChargeData data) {
        return new Przelewy24BlikChargeByCodeBody(
                data.getToken().getValue(),
                data.getBlikCode(),
                data.getAlias().map(BlikAlias::getValue).orElse(null),
                data.getAlias().map(BlikAlias::getLabel).orElse(null),
                data.getRecurring().map(this::mapRecurring).orElse(null)
        );
    }

    public Przelewy24BlikChargeByAliasBody prepareBlikChargeByAliasBody(BlikAliasChargeData data) {
        return new Przelewy24BlikChargeByAliasBody(
                data.getToken().getValue(),
                data.isChargedByAlternativeKey() ? "alternativeKey" : "alias",
                data.getAlternativeKey().orElse(null),
                data.getAliasOverride().map(BlikAlias::getValue).orElse(null),
                data.getAliasOverride().map(BlikAlias::getLabel).orElse(null),
                data.getRecurring().map(this::mapRecurring).orElse(null)
        );
    }

    private Przelewy24RecurringBody mapRecurring(BlikRecurring recurring) {
        return new Przelewy24RecurringBody(
                recurring.getType(),
                recurring.getExpirationDate().format(DateTimeFormatter.ISO_OFFSET_DATE_TIME),
                recurring.getFrequency().orElse(null),
                recurring.getTotalLimitAmount().map(Przelewy24AmountConverter::toPositiveMinorUnits).orElse(null),
                recurring.getLimitAmount().map(Przelewy24AmountConverter::toPositiveMinorUnits).orElse(null),
                recurring.getTotalLimitCount().orElse(null),
                recurring.getAvailableBanks().orElse(null)
        );
    }

    private static String formatCardDate(YearMonth expiryDate) {
        return String.format("%02d%04d", expiryDate.getMonthValue(), expiryDate.getYear());
    }
}

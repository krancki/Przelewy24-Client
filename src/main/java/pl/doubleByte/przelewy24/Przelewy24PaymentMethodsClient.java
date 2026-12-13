package pl.doubleByte.przelewy24;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import pl.doubleByte.przelewy24.facade.PaymentMethodInfo;
import pl.doubleByte.przelewy24.facade.PaymentMethods;
import pl.doubleByte.przelewy24.facade.PaymentMethodsQuery;
import pl.doubleByte.przelewy24.facade.Przelewy24PaymentMethodsApi;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.StringJoiner;

import static pl.doubleByte.przelewy24.Przelewy24ResponseValues.orEmpty;
import static pl.doubleByte.przelewy24.Przelewy24ResponseValues.orZero;

class Przelewy24PaymentMethodsClient implements Przelewy24PaymentMethodsApi {

    private static final String PAYMENT_METHODS_ENDPOINT = "/api/v1/payment/methods/";

    private final Przelewy24HttpTransport transport;

    Przelewy24PaymentMethodsClient(Przelewy24HttpTransport transport) {
        this.transport = transport;
    }

    @Override
    public PaymentMethods getPaymentMethods(PaymentMethodsQuery query) {
        String operation = "payment methods lookup";
        StringJoiner parameters = new StringJoiner("&", "?", "").setEmptyValue("");
        query.getAmount().ifPresent(amount -> parameters.add("amount=" + Przelewy24AmountConverter.toPositiveMinorUnits(amount)));
        query.getCurrency().ifPresent(currency -> parameters.add("currency=" + Przelewy24HttpTransport.encode(currency)));

        HttpResponse<String> response = transport.get(operation, PAYMENT_METHODS_ENDPOINT + query.getLanguage().code() + parameters);
        if (response.statusCode() == 404) {
            return new PaymentMethods(List.of(), List.of());
        }
        transport.requireSuccess(operation, response);
        PaymentMethodsResponse methods = transport.read(operation, response, PaymentMethodsResponse.class);
        return new PaymentMethods(
                orEmpty(methods.data()).stream().map(PaymentMethodData::toPaymentMethodInfo).toList(),
                orEmpty(methods.agreements())
        );
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PaymentMethodsResponse(List<PaymentMethodData> data, List<Object> agreements) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PaymentMethodData(Integer id, String name, String group, String subgroup, Boolean status, String imgUrl,
                                     String mobileImgUrl, Boolean mobile, PaymentMethodInfo.AvailabilityHours availabilityHours) {

        PaymentMethodInfo toPaymentMethodInfo() {
            return new PaymentMethodInfo(orZero(id), name, group, subgroup, Boolean.TRUE.equals(status), imgUrl, mobileImgUrl,
                    Boolean.TRUE.equals(mobile), availabilityHours);
        }
    }
}

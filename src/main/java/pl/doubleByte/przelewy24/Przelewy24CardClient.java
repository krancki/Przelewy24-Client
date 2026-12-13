package pl.doubleByte.przelewy24;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import pl.doubleByte.przelewy24.facade.CardChargeResult;
import pl.doubleByte.przelewy24.facade.CardInfo;
import pl.doubleByte.przelewy24.facade.CardPaymentData;
import pl.doubleByte.przelewy24.facade.OrderId;
import pl.doubleByte.przelewy24.facade.Przelewy24CardApi;
import pl.doubleByte.przelewy24.facade.TransactionToken;

import java.net.http.HttpResponse;
import java.util.Optional;

import static pl.doubleByte.przelewy24.Przelewy24ResponseValues.orZero;

class Przelewy24CardClient implements Przelewy24CardApi {

    private static final String CARD_INFO_ENDPOINT = "/api/v1/card/info/";
    private static final String CARD_CHARGE_ENDPOINT = "/api/v1/card/charge";
    private static final String CARD_CHARGE_WITH_3DS_ENDPOINT = "/api/v1/card/chargeWith3ds";
    private static final String CARD_PAY_ENDPOINT = "/api/v1/card/pay";

    private final Przelewy24HttpTransport transport;
    private final Przelewy24RequestBodyMapper requestBodyMapper;

    Przelewy24CardClient(Przelewy24HttpTransport transport, Przelewy24RequestBodyMapper requestBodyMapper) {
        this.transport = transport;
        this.requestBodyMapper = requestBodyMapper;
    }

    @Override
    public Optional<CardInfo> findCardInfo(OrderId orderId) {
        String operation = "card info lookup";
        HttpResponse<String> response = transport.get(operation, CARD_INFO_ENDPOINT + orderId.getValue());
        if (response.statusCode() == 404) {
            return Optional.empty();
        }
        transport.requireSuccess(operation, response, Przelewy24ServiceAvailability.ENABLED_ON_REQUEST);
        return Optional.of(transport.requirePresent(operation, response, transport.read(operation, response, CardInfoResponse.class).data()));
    }

    @Override
    public CardChargeResult chargeCard(TransactionToken transactionToken) {
        return charge("card charge", CARD_CHARGE_ENDPOINT, new Przelewy24TokenBody(transactionToken.getValue()));
    }

    @Override
    public CardChargeResult chargeCardWith3ds(TransactionToken transactionToken) {
        return charge("card charge with 3DS", CARD_CHARGE_WITH_3DS_ENDPOINT, new Przelewy24TokenBody(transactionToken.getValue()));
    }

    @Override
    public CardChargeResult payByCard(CardPaymentData cardPaymentData) {
        return charge("card payment", CARD_PAY_ENDPOINT, requestBodyMapper.prepareCardPayBody(cardPaymentData));
    }

    private CardChargeResult charge(String operation, String path, Object body) {
        HttpResponse<String> response = transport.post(operation, path, body);
        transport.requireSuccess(operation, response, Przelewy24ServiceAvailability.ENABLED_ON_REQUEST);
        CardChargeData data = transport.requirePresent(operation, response, transport.read(operation, response, CardChargeResponse.class).data());
        if (response.statusCode() == 201 && data.redirectUrl() != null) {
            return CardChargeResult.requires3ds(OrderId.of(orZero(data.orderId())), data.redirectUrl());
        }
        return CardChargeResult.completed(OrderId.of(orZero(data.orderId())));
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record CardInfoResponse(CardInfo data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record CardChargeResponse(CardChargeData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record CardChargeData(Long orderId, String redirectUrl) {
    }
}

package pl.doubleByte.przelewy24;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import pl.doubleByte.przelewy24.facade.BlikAliasChargeData;
import pl.doubleByte.przelewy24.facade.BlikAliasInfo;
import pl.doubleByte.przelewy24.facade.BlikAlternativeKey;
import pl.doubleByte.przelewy24.facade.BlikChargeResult;
import pl.doubleByte.przelewy24.facade.BlikCodeChargeData;
import pl.doubleByte.przelewy24.facade.OrderId;
import pl.doubleByte.przelewy24.facade.Przelewy24BlikApi;

import java.net.http.HttpResponse;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static pl.doubleByte.przelewy24.Przelewy24ResponseValues.orEmpty;
import static pl.doubleByte.przelewy24.Przelewy24ResponseValues.orZero;

class Przelewy24BlikClient implements Przelewy24BlikApi {

    private static final String CHARGE_BY_CODE_ENDPOINT = "/api/v1/paymentMethod/blik/chargeByCode";
    private static final String CHARGE_BY_ALIAS_ENDPOINT = "/api/v1/paymentMethod/blik/chargeByAlias";
    private static final String ALIASES_BY_EMAIL_ENDPOINT = "/api/v1/paymentMethod/blik/getAliasesByEmail/";

    private final Przelewy24HttpTransport transport;
    private final Przelewy24RequestBodyMapper requestBodyMapper;

    Przelewy24BlikClient(Przelewy24HttpTransport transport, Przelewy24RequestBodyMapper requestBodyMapper) {
        this.transport = transport;
        this.requestBodyMapper = requestBodyMapper;
    }

    @Override
    public BlikChargeResult chargeBlikByCode(BlikCodeChargeData blikCodeChargeData) {
        return charge("BLIK charge by code", CHARGE_BY_CODE_ENDPOINT, requestBodyMapper.prepareBlikChargeByCodeBody(blikCodeChargeData));
    }

    @Override
    public BlikChargeResult chargeBlikByAlias(BlikAliasChargeData blikAliasChargeData) {
        return charge("BLIK charge by alias", CHARGE_BY_ALIAS_ENDPOINT, requestBodyMapper.prepareBlikChargeByAliasBody(blikAliasChargeData));
    }

    @Override
    public List<BlikAliasInfo> getBlikAliasesByEmail(String email) {
        return getAliases(ALIASES_BY_EMAIL_ENDPOINT + Przelewy24HttpTransport.encode(requireEmail(email)));
    }

    @Override
    public List<BlikAliasInfo> getCustomBlikAliasesByEmail(String email) {
        return getAliases(ALIASES_BY_EMAIL_ENDPOINT + Przelewy24HttpTransport.encode(requireEmail(email)) + "/custom");
    }

    private BlikChargeResult charge(String operation, String path, Object body) {
        HttpResponse<String> response = transport.post(operation, path, body);
        if (response.statusCode() == 409) {
            throwWhenAliasIsAmbiguous(response);
        }
        transport.requireSuccess(operation, response, Przelewy24ServiceAvailability.ENABLED_ON_REQUEST);
        BlikChargeData data = transport.requirePresent(operation, response, transport.read(operation, response, BlikChargeResponse.class).data());
        return new BlikChargeResult(OrderId.of(orZero(data.orderId())), data.message());
    }

    private List<BlikAliasInfo> getAliases(String path) {
        String operation = "BLIK aliases lookup";
        HttpResponse<String> response = transport.get(operation, path);
        if (response.statusCode() == 404) {
            return List.of();
        }
        transport.requireSuccess(operation, response, Przelewy24ServiceAvailability.ENABLED_ON_REQUEST);
        return orEmpty(transport.read(operation, response, BlikAliasesResponse.class).data());
    }

    private void throwWhenAliasIsAmbiguous(HttpResponse<String> response) {
        Map<?, ?> body = transport.readMapOrEmpty(response);
        if (!(body.get("error") instanceof Map<?, ?> error) || !(error.get("alternativeKeys") instanceof List<?> keys)) {
            return;
        }
        List<BlikAlternativeKey> alternativeKeys = keys.stream()
                .map(Przelewy24BlikClient::toAlternativeKey)
                .toList();
        Object message = error.get("message");
        throw new BlikAliasAmbiguousException(message == null ? null : String.valueOf(message), alternativeKeys);
    }

    @SuppressWarnings("unchecked")
    private static BlikAlternativeKey toAlternativeKey(Object item) {
        if (item instanceof Map<?, ?> map) {
            Map<String, Object> data = (Map<String, Object>) map;
            return new BlikAlternativeKey(firstText(data, "alternativeKey", "key", "value"), firstText(data, "label", "name"), Map.copyOf(withoutNulls(data)));
        }
        return new BlikAlternativeKey(String.valueOf(item), null, Map.of());
    }

    private static String firstText(Map<String, Object> data, String... names) {
        for (String name : names) {
            Object value = data.get(name);
            if (value != null) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    private static Map<String, Object> withoutNulls(Map<String, Object> data) {
        Map<String, Object> result = new LinkedHashMap<>();
        data.forEach((name, value) -> {
            if (value != null) {
                result.put(name, value);
            }
        });
        return result;
    }

    private static String requireEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("Email is required");
        }
        return email;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BlikChargeResponse(BlikChargeData data) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BlikChargeData(Long orderId, String message) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record BlikAliasesResponse(List<BlikAliasInfo> data) {
    }
}

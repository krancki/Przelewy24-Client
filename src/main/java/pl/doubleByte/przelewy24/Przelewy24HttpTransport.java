package pl.doubleByte.przelewy24;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

@Slf4j
class Przelewy24HttpTransport {

    private static final int MAX_ERROR_MESSAGE_LENGTH = 300;

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper;
    private final Przelewy24Properties properties;
    private final Duration requestTimeout;

    Przelewy24HttpTransport(HttpClient httpClient, ObjectMapper objectMapper, Przelewy24Properties properties, Duration requestTimeout) {
        this.httpClient = httpClient;
        this.objectMapper = objectMapper;
        this.properties = properties;
        this.requestTimeout = requestTimeout;
        warnWhenApiUrlIsNotHttps(properties.getPayment24Url());
    }

    HttpResponse<String> get(String operation, String path) {
        return send(operation, baseRequest(path).GET().build());
    }

    HttpResponse<String> post(String operation, String path, Object body) {
        return send(operation, baseRequest(path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build());
    }

    HttpResponse<String> put(String operation, String path, Object body) {
        return send(operation, baseRequest(path)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                .build());
    }

    void requireSuccess(String operation, HttpResponse<String> response) {
        requireSuccess(operation, response, Przelewy24ServiceAvailability.ENABLED_BY_DEFAULT);
    }

    void requireSuccess(String operation, HttpResponse<String> response, Przelewy24ServiceAvailability availability) {
        if (isNotSuccessful(response)) {
            throw Przelewy24ApiException.unexpectedStatus(operation, response.statusCode(), extractErrorMessage(response), availability);
        }
    }

    static boolean isNotSuccessful(HttpResponse<String> response) {
        return response.statusCode() < 200 || response.statusCode() >= 300;
    }

    <T> T read(String operation, HttpResponse<String> response, Class<T> type) {
        T body;
        try {
            body = objectMapper.readValue(response.body(), type);
        } catch (JacksonException e) {
            throw Przelewy24ApiException.invalidResponse(operation, response.statusCode(), e);
        }
        return requirePresent(operation, response, body);
    }

    <T> T requirePresent(String operation, HttpResponse<String> response, T value) {
        if (value == null) {
            throw Przelewy24ApiException.invalidResponse(operation, response.statusCode(), null);
        }
        return value;
    }

    Map<?, ?> readMapOrEmpty(HttpResponse<String> response) {
        try {
            Map<?, ?> body = objectMapper.readValue(response.body(), Map.class);
            return body == null ? Map.of() : body;
        } catch (RuntimeException e) {
            return Map.of();
        }
    }

    String extractErrorMessage(HttpResponse<String> response) {
        Object error = readMapOrEmpty(response).get("error");
        if (error == null) {
            return null;
        }
        if (error instanceof Map<?, ?> errorObject && errorObject.get("message") != null) {
            error = errorObject.get("message");
        }
        String message = String.valueOf(error);
        return message.length() > MAX_ERROR_MESSAGE_LENGTH ? message.substring(0, MAX_ERROR_MESSAGE_LENGTH) : message;
    }

    static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private HttpRequest.Builder baseRequest(String path) {
        return HttpRequest.newBuilder()
                .uri(URI.create(properties.getPayment24Url() + path))
                .timeout(requestTimeout)
                .header("Authorization", "Basic " + prepareAuth());
    }

    private HttpResponse<String> send(String operation, HttpRequest request) {
        try {
            return httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw Przelewy24ApiException.communicationFailure(operation, e);
        } catch (IOException e) {
            throw Przelewy24ApiException.communicationFailure(operation, e);
        }
    }

    private String prepareAuth() {
        String auth = properties.getMerchantDetails().getPosId().getValue() + ":" + properties.getReportsKey();
        return Base64.getEncoder().encodeToString(auth.getBytes(StandardCharsets.UTF_8));
    }

    private static void warnWhenApiUrlIsNotHttps(String apiUrl) {
        if (apiUrl == null || !apiUrl.startsWith("https://")) {
            log.atWarn().log("Przelewy24 API URL does not use HTTPS, credentials will be sent unencrypted: {}", apiUrl);
        }
    }
}

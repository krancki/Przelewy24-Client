package pl.doubleByte.przelewy24;

import pl.doubleByte.przelewy24.facade.Przelewy24ApiClient;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.time.Duration;

public final class Przelewy24ApiClientFactory {

    private static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration DEFAULT_REQUEST_TIMEOUT = Duration.ofSeconds(30);

    private Przelewy24ApiClientFactory() {
    }

    public static PropertiesStep builder() {
        return new Builder();
    }

    public static Przelewy24ApiClient inMemory() {
        return new InMemoryPrzelewy24ApiClient();
    }

    public interface PropertiesStep {
        OptionalStep properties(Przelewy24Properties properties);
    }

    public interface OptionalStep {
        OptionalStep httpClient(HttpClient httpClient);

        OptionalStep objectMapper(ObjectMapper objectMapper);

        OptionalStep requestTimeout(Duration requestTimeout);

        Przelewy24ApiClient build();
    }

    private static class Builder implements PropertiesStep, OptionalStep {
        private Przelewy24Properties properties;
        private HttpClient httpClient;
        private ObjectMapper objectMapper;
        private Duration requestTimeout = DEFAULT_REQUEST_TIMEOUT;

        @Override
        public OptionalStep properties(Przelewy24Properties properties) {
            if (properties == null) {
                throw new IllegalArgumentException("Przelewy24 properties are required");
            }
            if (properties.getMerchantDetails() == null) {
                throw new IllegalArgumentException("Merchant details are required");
            }
            if (properties.getPayment24Url() == null || properties.getPayment24Url().isBlank()) {
                throw new IllegalArgumentException("Przelewy24 API URL is required");
            }
            this.properties = properties;
            return this;
        }

        @Override
        public OptionalStep httpClient(HttpClient httpClient) {
            if (httpClient == null) {
                throw new IllegalArgumentException("HTTP client must not be null, skip this call to use the default one");
            }
            this.httpClient = httpClient;
            return this;
        }

        @Override
        public OptionalStep objectMapper(ObjectMapper objectMapper) {
            if (objectMapper == null) {
                throw new IllegalArgumentException("Object mapper must not be null, skip this call to use the default one");
            }
            this.objectMapper = objectMapper;
            return this;
        }

        @Override
        public OptionalStep requestTimeout(Duration requestTimeout) {
            if (requestTimeout == null || requestTimeout.isNegative() || requestTimeout.isZero()) {
                throw new IllegalArgumentException("Request timeout must be positive");
            }
            this.requestTimeout = requestTimeout;
            return this;
        }

        @Override
        public Przelewy24ApiClient build() {
            return new DefaultPrzelewy24ApiApiClient(
                    httpClient != null ? httpClient : defaultHttpClient(),
                    properties,
                    objectMapper != null ? objectMapper : JsonMapper.builder().build(),
                    requestTimeout
            );
        }

        private static HttpClient defaultHttpClient() {
            return HttpClient.newBuilder()
                    .connectTimeout(DEFAULT_CONNECT_TIMEOUT)
                    .build();
        }
    }
}

package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.facade.Przelewy24ApiClient;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Przelewy24ApiClientFactoryTest {

    @Test
    void shouldCreateRealClientWithDefaults() {
        // when
        Przelewy24ApiClient client = Przelewy24ApiClientFactory.builder()
                .properties(SamplePrzelewy24Properties.sample())
                .build();

        // then
        assertThat(client).isInstanceOf(DefaultPrzelewy24ApiApiClient.class);
    }

    @Test
    void shouldCreateInMemoryClient() {
        // when
        Przelewy24ApiClient client = Przelewy24ApiClientFactory.inMemory();

        // then
        assertThat(client).isInstanceOf(InMemoryPrzelewy24ApiClient.class);
    }

    @Test
    void shouldRequireProperties() {
        // when & then
        assertThatThrownBy(() -> Przelewy24ApiClientFactory.builder().properties(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("properties");
    }

    @Test
    void shouldRequireApiUrl() {
        // when & then
        assertThatThrownBy(() -> Przelewy24ApiClientFactory.builder()
                .properties(SamplePrzelewy24Properties.withApiUrl(" ")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("API URL");
    }

    @Test
    void shouldRejectNotPositiveRequestTimeout() {
        // when & then
        assertThatThrownBy(() -> Przelewy24ApiClientFactory.builder()
                .properties(SamplePrzelewy24Properties.sample())
                .requestTimeout(Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("timeout");
    }

    @Test
    void shouldRejectNullHttpClient() {
        // when & then
        assertThatThrownBy(() -> Przelewy24ApiClientFactory.builder()
                .properties(SamplePrzelewy24Properties.sample())
                .httpClient(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("HTTP client");
    }

    @Test
    void shouldRejectNullObjectMapper() {
        // when & then
        assertThatThrownBy(() -> Przelewy24ApiClientFactory.builder()
                .properties(SamplePrzelewy24Properties.sample())
                .objectMapper(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Object mapper");
    }
}

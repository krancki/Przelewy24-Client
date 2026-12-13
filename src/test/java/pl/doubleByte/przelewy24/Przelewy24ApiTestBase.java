package pl.doubleByte.przelewy24;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.verification.LoggedRequest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import pl.doubleByte.przelewy24.facade.*;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import java.net.http.HttpClient;
import java.util.Map;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;

abstract class Przelewy24ApiTestBase {

    protected static final WireMockServer SERVER = new WireMockServer(options().dynamicPort());
    protected static final ObjectMapper OBJECT_MAPPER = JsonMapper.builder().build();

    protected final Przelewy24ApiStubber stubber = new Przelewy24ApiStubber(SERVER);
    protected Przelewy24ApiClient client;

    @BeforeAll
    static void startServer() {
        if (!SERVER.isRunning()) {
            SERVER.start();
            Runtime.getRuntime().addShutdownHook(new Thread(SERVER::stop));
        }
    }

    @BeforeEach
    void setUpClient() {
        SERVER.resetAll();
        client = Przelewy24ApiClientFactory.builder()
                .properties(SamplePrzelewy24Properties.withApiUrl(SERVER.baseUrl()))
                .httpClient(HttpClient.newHttpClient())
                .objectMapper(OBJECT_MAPPER)
                .build();
    }

    @SuppressWarnings("unchecked")
    protected static Map<String, Object> bodyOf(LoggedRequest request) {
        return OBJECT_MAPPER.readValue(request.getBodyAsString(), Map.class);
    }

    @SuppressWarnings("unchecked")
    protected static Map<String, Object> asMap(Object value) {
        return (Map<String, Object>) value;
    }
}

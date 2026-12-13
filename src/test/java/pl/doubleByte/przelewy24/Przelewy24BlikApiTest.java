package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.facade.*;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

class Przelewy24BlikApiTest extends Przelewy24ApiTestBase {

    @Test
    void shouldChargeBlikByCodeWithoutOptionalFields() {
        // given
        stubber.shouldChargeBlikByCode();

        // when
        BlikChargeResult result = client.chargeBlikByCode(BlikCodeChargeData.builder()
                .token(TransactionToken.of(SampleRequests.TOKEN))
                .blikCode("777123")
                .build());

        // then
        assertThat(result.orderId()).isEqualTo(OrderId.of(SampleRequests.ORDER_ID));
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/paymentMethod/blik/chargeByCode")))
                .containsOnlyKeys("token", "blikCode")
                .containsEntry("blikCode", "777123");
    }

    @Test
    void shouldChargeBlikByCodeRegisteringRecurringAlias() {
        // given
        stubber.shouldChargeBlikByCode();

        // when
        client.chargeBlikByCode(BlikCodeChargeData.builder()
                .token(TransactionToken.of(SampleRequests.TOKEN))
                .blikCode("777123")
                .alias(BlikAlias.of("alias-1", "Moje konto"))
                .recurring(BlikRecurring.builder()
                        .type("M")
                        .expirationDate(OffsetDateTime.of(2027, 12, 31, 0, 0, 0, 0, ZoneOffset.UTC))
                        .limitAmount(new BigDecimal("100.00"))
                        .build())
                .build());

        // then
        Map<String, Object> body = bodyOf(stubber.lastRequestTo("/api/v1/paymentMethod/blik/chargeByCode"));
        assertThat(body)
                .containsEntry("aliasValue", "alias-1")
                .containsEntry("aliasLabel", "Moje konto");
        assertThat(asMap(body.get("recurring")))
                .containsEntry("type", "M")
                .containsEntry("expirationDate", "2027-12-31T00:00:00Z")
                .containsEntry("limitAmount", 10000)
                .doesNotContainKey("frequency");
    }

    @Test
    void shouldChargeBlikByAlias() {
        // given
        stubber.shouldChargeBlikByAlias();

        // when
        client.chargeBlikByAlias(BlikAliasChargeData.builder()
                .token(TransactionToken.of(SampleRequests.TOKEN))
                .byAlias()
                .build());

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/paymentMethod/blik/chargeByAlias")))
                .containsOnlyKeys("token", "type")
                .containsEntry("type", "alias");
    }

    @Test
    void shouldChargeBlikByAlternativeKey() {
        // given
        stubber.shouldChargeBlikByAlias();

        // when
        client.chargeBlikByAlias(BlikAliasChargeData.builder()
                .token(TransactionToken.of(SampleRequests.TOKEN))
                .byAlternativeKey("key-2")
                .build());

        // then
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/paymentMethod/blik/chargeByAlias")))
                .containsEntry("type", "alternativeKey")
                .containsEntry("alternativeKey", "key-2");
    }

    @Test
    void shouldThrowApiExceptionWhenBlikAliasIsAmbiguous() {
        // given
        stubber.shouldRejectAmbiguousBlikAlias();

        // when & then
        assertThatThrownBy(() -> client.chargeBlikByAlias(BlikAliasChargeData.builder()
                .token(TransactionToken.of(SampleRequests.TOKEN))
                .byAlias()
                .build()))
                .isInstanceOf(Przelewy24ApiException.class)
                .hasMessageContaining("HTTP 409");
    }

    @Test
    void shouldReturnBlikAliasesByEmail() {
        // given
        stubber.shouldReturnBlikAliases("/api/v1/paymentMethod/blik/getAliasesByEmail/jan%40example.com");

        // when
        List<BlikAliasInfo> aliases = client.getBlikAliasesByEmail("jan@example.com");

        // then
        assertThat(aliases).singleElement().satisfies(alias -> {
            assertThat(alias.value()).isEqualTo("alias-1");
            assertThat(alias.status()).isEqualTo("REGISTERED");
        });
    }

    @Test
    void shouldReturnCustomBlikAliasesByEmail() {
        // given
        stubber.shouldReturnBlikAliases("/api/v1/paymentMethod/blik/getAliasesByEmail/jan%40example.com/custom");

        // when
        List<BlikAliasInfo> aliases = client.getCustomBlikAliasesByEmail("jan@example.com");

        // then
        assertThat(aliases).hasSize(1);
    }

    @Test
    void shouldReturnNoBlikAliasesWhenNoneExist() {
        // given
        stubber.shouldNotFindBlikAliases();

        // when & then
        assertThat(client.getBlikAliasesByEmail("jan@example.com")).isEmpty();
    }

    @Test
    void shouldExposeAlternativeKeysWhenBlikAliasIsAmbiguous() {
        // given
        stubber.shouldRejectAmbiguousBlikAliasWithAlternatives();

        // when & then
        assertThatThrownBy(() -> client.chargeBlikByAlias(BlikAliasChargeData.builder()
                .token(TransactionToken.of(SampleRequests.TOKEN))
                .byAlias()
                .build()))
                .isInstanceOfSatisfying(BlikAliasAmbiguousException.class, exception -> {
                    assertThat(exception.getStatusCode()).isEqualTo(409);
                    assertThat(exception.getErrorMessage()).isEqualTo("Alias is ambiguous");
                    assertThat(exception.getAlternativeKeys())
                            .extracting(BlikAlternativeKey::key, BlikAlternativeKey::label)
                            .containsExactly(tuple("key-1", "PKO BP"), tuple("key-2", "mBank"));
                });
    }
}

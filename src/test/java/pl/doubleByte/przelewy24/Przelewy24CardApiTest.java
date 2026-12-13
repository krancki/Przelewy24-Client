package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.facade.*;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class Przelewy24CardApiTest extends Przelewy24ApiTestBase {

    @Test
    void shouldFindCardInfo() {
        // given
        stubber.shouldReturnCardInfo();

        // when
        Optional<CardInfo> cardInfo = client.findCardInfo(OrderId.of(SampleRequests.ORDER_ID));

        // then
        assertThat(cardInfo).hasValueSatisfying(info -> {
            assertThat(info.refId()).isEqualTo("ref-1");
            assertThat(info.mask()).isEqualTo("xxxx-1111");
        });
    }

    @Test
    void shouldChargeCardWithoutRedirect() {
        // given
        stubber.shouldChargeCard();

        // when
        CardChargeResult result = client.chargeCard(TransactionToken.of(SampleRequests.TOKEN));

        // then
        assertThat(result.orderId()).isEqualTo(OrderId.of(SampleRequests.ORDER_ID));
        assertThat(result.isRedirectTo3dsRequired()).isFalse();
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/card/charge"))).containsEntry("token", SampleRequests.TOKEN);
    }

    @Test
    void shouldReturnRedirectWhenCardChargeRequires3ds() {
        // given
        stubber.shouldRequire3dsForCardCharge();

        // when
        CardChargeResult result = client.chargeCardWith3ds(TransactionToken.of(SampleRequests.TOKEN));

        // then
        assertThat(result.isRedirectTo3dsRequired()).isTrue();
        assertThat(result.getRedirectUrl()).contains("https://3ds.example.com");
    }

    @Test
    void shouldPayByCardWithExpiryDateInMonthYearFormat() {
        // given
        stubber.shouldPayByCard();

        // when
        CardChargeResult result = client.payByCard(SampleRequests.cardPayment("4111111111111111", "737"));

        // then
        assertThat(result.orderId()).isEqualTo(OrderId.of(SampleRequests.ORDER_ID));
        assertThat(bodyOf(stubber.lastRequestTo("/api/v1/card/pay")))
                .containsEntry("transactionToken", SampleRequests.TOKEN)
                .containsEntry("cardNumber", "4111111111111111")
                .containsEntry("cardDate", "122030")
                .containsEntry("cvv", "737")
                .containsEntry("clientName", "Jan Kowalski");
    }

    @Test
    void shouldExplainThatCardServiceMayBeDisabledWhenAuthenticationFails() {
        // given
        stubber.shouldDenyCardChargeAccess();

        // when & then
        assertThatThrownBy(() -> client.chargeCard(TransactionToken.of(SampleRequests.TOKEN)))
                .isInstanceOf(Przelewy24ApiException.class)
                .hasMessageContaining("HTTP 401")
                .hasMessageContaining("not enabled by default");
    }

    @Test
    void shouldThrowApiExceptionOnServerError() {
        // given
        stubber.shouldFailWithServerError("/api/v1/card/charge");

        // when & then
        assertThatThrownBy(() -> client.chargeCard(TransactionToken.of(SampleRequests.TOKEN)))
                .isInstanceOf(Przelewy24ApiException.class)
                .hasMessageContaining("HTTP 500");
    }
}

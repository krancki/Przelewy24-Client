package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;
import pl.doubleByte.przelewy24.facade.*;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class Przelewy24PaymentMethodsApiTest extends Przelewy24ApiTestBase {

    @Test
    void shouldReturnPaymentMethodsForAmountInMinorUnits() {
        // given
        stubber.shouldReturnPaymentMethods();

        // when
        PaymentMethods methods = client.getPaymentMethods(PaymentMethodsQuery.builder()
                .language(PaymentMethodsLanguage.PL)
                .amount(new BigDecimal("1.50"))
                .currency("PLN")
                .build());

        // then
        assertThat(methods.agreements()).containsExactly("regulamin");
        assertThat(methods.methods()).singleElement().satisfies(method -> {
            assertThat(method.id()).isEqualTo(154);
            assertThat(method.name()).isEqualTo("BLIK");
            assertThat(method.active()).isTrue();
            assertThat(method.availabilityHours().saturday()).isEqualTo("00-24");
        });
        assertThat(stubber.lastRequestTo("/api/v1/payment/methods/pl?amount=150&currency=PLN")).isNotNull();
    }
}

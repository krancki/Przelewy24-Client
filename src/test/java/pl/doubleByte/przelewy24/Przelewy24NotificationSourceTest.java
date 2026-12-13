package pl.doubleByte.przelewy24;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class Przelewy24NotificationSourceTest {

    @ParameterizedTest
    @ValueSource(strings = {"5.252.202.255", "5.252.202.254", "20.215.81.124", "193.178.213.0", "193.178.213.255",
            "91.220.177.17", "20.215.183.48", "20.215.183.63", "134.112.88.8", "134.112.88.15"})
    void shouldTrustPrzelewy24Servers(String ipAddress) {
        // when & then
        assertThat(Przelewy24NotificationSource.isTrustedAddress(ipAddress)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"5.252.202.253", "20.215.81.125", "193.178.214.1", "20.215.183.64", "134.112.88.16",
            "10.0.0.1", "256.1.1.1", "1.2.3", "::1", "abc"})
    void shouldNotTrustOtherAddresses(String ipAddress) {
        // when & then
        assertThat(Przelewy24NotificationSource.isTrustedAddress(ipAddress)).isFalse();
    }

    @ParameterizedTest
    @NullAndEmptySource
    void shouldNotTrustMissingAddress(String ipAddress) {
        // when & then
        assertThat(Przelewy24NotificationSource.isTrustedAddress(ipAddress)).isFalse();
    }
}

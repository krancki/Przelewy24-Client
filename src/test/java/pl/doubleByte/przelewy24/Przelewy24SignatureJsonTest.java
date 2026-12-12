package pl.doubleByte.przelewy24;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class Przelewy24SignatureJsonTest {

    @Test
    void shouldBuildJsonInGivenOrderWithoutWhitespace() {
        // when
        String json = Przelewy24SignatureJson.create()
                .add("sessionId", "session-1")
                .add("merchantId", 11111)
                .add("3ds", true)
                .build();

        // then
        assertThat(json).isEqualTo("{\"sessionId\":\"session-1\",\"merchantId\":11111,\"3ds\":true}");
    }

    @Test
    void shouldNotEscapeUnicodeAndSlashesLikePhpJsonEncodeWithP24Flags() {
        // when
        String json = Przelewy24SignatureJson.create()
                .add("statement", "zażółć/gęślą")
                .build();

        // then
        assertThat(json).isEqualTo("{\"statement\":\"zażółć/gęślą\"}");
    }

    @Test
    void shouldEscapeQuotesBackslashesAndControlCharacters() {
        // when
        String json = Przelewy24SignatureJson.create()
                .add("value", "a\"b\\c\nd\u0001")
                .build();

        // then
        assertThat(json).isEqualTo("{\"value\":\"a\\\"b\\\\c\\nd\\u0001\"}");
    }

    @Test
    void shouldWriteNullForMissingString() {
        // when
        String json = Przelewy24SignatureJson.create()
                .add("statement", (String) null)
                .build();

        // then
        assertThat(json).isEqualTo("{\"statement\":null}");
    }
}

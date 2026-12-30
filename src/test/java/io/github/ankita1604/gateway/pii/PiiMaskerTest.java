package io.github.ankita1604.gateway.pii;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;

import java.time.Duration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Every value here is made up. The card numbers are the public test numbers that card networks publish. */
class PiiMaskerTest {

    private final PiiMasker masker = new PiiMasker();

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            Write to asha.k+news@example.co.in today | Write to [EMAIL] today
            Mail a@example.com.                      | Mail [EMAIL].
            Call 9876543210                          | Call [MOBILE]
            Call +91 98765 43210 now                 | Call [MOBILE] now
            Call 098765-43210                        | Call [MOBILE]
            My PAN is ABCPK1234L                     | My PAN is [PAN]
            my pan is abcpk1234l                     | my pan is [PAN]
            Card 4111 1111 1111 1111                 | Card [CARD]
            Card 4111-1111-1111-1111, cvv 123        | Card [CARD], cvv 123
            Card 4111 1111 1111 1111 123             | Card [CARD] 123
            Ref 1234 4111 1111 1111 1111             | Ref 1234 [CARD]
            Card 378282246310005                     | Card [CARD]
            """)
    void masksPersonalData(String text, String expected) {
        assertThat(masker.mask(text).text()).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "Order 4111 1111 1111 1112 is late",
            "Order 1234567890123456 is late",
            "Reference 5876543210",
            "Invoice 98765432101",
            "Part ABCDE1234F",
            "Follow @example on social media",
            "The year 2026 had 365 days"
    })
    void leavesOtherTextAlone(String text) {
        MaskedText result = masker.mask(text);

        assertThat(result.text()).isEqualTo(text);
        assertThat(result.found()).isEmpty();
    }

    @Test
    void masksSeveralKindsAndReportsThem() {
        MaskedText result = masker.mask("I am a@example.com, 9876543210, PAN ABCPK1234L, card 4111111111111111");

        assertThat(result.text()).isEqualTo("I am [EMAIL], [MOBILE], PAN [PAN], card [CARD]");
        assertThat(result.found()).containsExactlyInAnyOrder(PiiType.values());
    }

    @ParameterizedTest
    @ValueSource(strings = {"a", "1", "a.", "1234 ", "a@a.", "@"})
    void staysFastOnRepetitiveInput(String unit) {
        String text = unit.repeat(4000 / unit.length());

        assertTimeoutPreemptively(Duration.ofSeconds(1), () -> masker.mask(text));
    }
}

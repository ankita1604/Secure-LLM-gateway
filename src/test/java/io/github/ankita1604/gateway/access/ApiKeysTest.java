package io.github.ankita1604.gateway.access;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.HexFormat;
import java.util.List;

import org.junit.jupiter.api.Test;

import io.github.ankita1604.gateway.GatewayProperties;

class ApiKeysTest {

    private static final String HASH = HexFormat.of().formatHex(ApiKeys.sha256("correct-key"));

    @Test
    void findsTheCallerByKey() {
        ApiKeys keys = keys("demo:" + HASH, "other:" + "0".repeat(64));

        assertThat(keys.findCaller("correct-key")).contains("demo");
        assertThat(keys.findCaller("wrong-key")).isEmpty();
        assertThat(keys.findCaller("")).isEmpty();
    }

    @Test
    void theHashItselfIsNotAKey() {
        assertThat(keys("demo:" + HASH).findCaller(HASH)).isEmpty();
    }

    @Test
    void refusesToStartWithARawKeyInTheSettings() {
        assertThatIllegalArgumentException().isThrownBy(() -> keys("demo:correct-key"))
                .withMessageNotContaining("correct-key");
    }

    private static ApiKeys keys(String... entries) {
        return new ApiKeys(new GatewayProperties(35, "unused", List.of(entries), null));
    }
}

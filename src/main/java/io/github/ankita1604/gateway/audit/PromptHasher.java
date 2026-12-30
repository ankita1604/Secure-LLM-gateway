package io.github.ankita1604.gateway.audit;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.stereotype.Component;

import io.github.ankita1604.gateway.GatewayProperties;

/**
 * Turns a prompt into a fixed-length code. The same prompt always gives the same code, so repeated
 * attacks can be counted without storing the text.
 *
 * <p>A plain SHA-256 would not be enough: someone holding the table could hash every possible phone
 * number and compare. HMAC mixes in a secret key, so guessing needs the key as well.
 */
@Component
public class PromptHasher {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec key;

    public PromptHasher(GatewayProperties properties) {
        this.key = new SecretKeySpec(properties.auditHashKey().getBytes(StandardCharsets.UTF_8), ALGORITHM);
    }

    public String hash(String prompt) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(key);
            return HexFormat.of().formatHex(mac.doFinal(prompt.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Every Java runtime must support " + ALGORITHM, ex);
        }
    }
}

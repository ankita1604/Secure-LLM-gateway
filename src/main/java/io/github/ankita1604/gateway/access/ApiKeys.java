package io.github.ankita1604.gateway.access;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;

import io.github.ankita1604.gateway.GatewayProperties;

/**
 * Knows who may call the gateway. Only hashes are stored, so a leaked setting does not reveal a key.
 *
 * <p>Plain SHA-256 is enough because keys are long and random. Passwords are short and guessable, so
 * they would need a slow hash such as bcrypt instead.
 */
@Component
public class ApiKeys {

    private static final Pattern ENTRY = Pattern.compile("([A-Za-z0-9_-]{1,40}):([0-9a-fA-F]{64})");

    private final Map<String, byte[]> hashByName = new LinkedHashMap<>();

    public ApiKeys(GatewayProperties properties) {
        for (String entry : properties.apiKeys()) {
            Matcher matcher = ENTRY.matcher(entry.strip());
            if (!matcher.matches()) {
                throw new IllegalArgumentException("Each API key must be written as name:sha256-in-hex");
            }
            hashByName.put(matcher.group(1), HexFormat.of().parseHex(matcher.group(2)));
        }
    }

    /** Returns the caller's name, or empty if the key is unknown. */
    public Optional<String> findCaller(String key) {
        byte[] hash = sha256(key);
        return hashByName.entrySet().stream()
                // Takes the same time wherever the first difference is, so timing gives no hints.
                .filter(entry -> MessageDigest.isEqual(entry.getValue(), hash))
                .map(Map.Entry::getKey)
                .findFirst();
    }

    static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("Every Java runtime must support SHA-256", ex);
        }
    }
}

package io.github.ankita1604.gateway.access;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import io.github.ankita1604.gateway.GatewayProperties.RateLimit;

/** Uses a real Redis, because the counting happens in a script that runs there. */
@Testcontainers(disabledWithoutDocker = true)
class RateLimiterTest {

    @Container
    static final GenericContainer<?> redis = new GenericContainer<>("redis:8-alpine").withExposedPorts(6379);

    private final RateLimit limit = new RateLimit(3, 20);
    private Instant now = Instant.parse("2027-01-01T00:00:00Z");
    private LettuceConnectionFactory connections;
    private RateLimiter limiter;

    @BeforeEach
    void connect() {
        connections = connectTo(redis.getHost(), redis.getFirstMappedPort());
        limiter = limiterUsing(connections);
        new StringRedisTemplate(connections).delete(List.of("rate-limit:asha", "rate-limit:ravi"));
    }

    @AfterEach
    void disconnect() {
        connections.destroy();
    }

    @Test
    void allowsTheBurstThenSaysHowLongToWait() {
        for (int i = 0; i < 3; i++) {
            assertThat(limiter.tryAcquire("asha")).isZero();
        }
        assertThat(limiter.tryAcquire("asha")).isEqualTo(Duration.ofSeconds(3));
    }

    @Test
    void waitingTheStatedTimeEarnsOneRequest() {
        IntStream.range(0, 3).forEach(i -> limiter.tryAcquire("asha"));
        now = now.plus(limiter.tryAcquire("asha"));

        assertThat(limiter.tryAcquire("asha")).isZero();
        assertThat(limiter.tryAcquire("asha")).isPositive();
    }

    @Test
    void countsEachCallerSeparately() {
        IntStream.range(0, 4).forEach(i -> limiter.tryAcquire("asha"));

        assertThat(limiter.tryAcquire("ravi")).isZero();
    }

    @Test
    void neverLetsParallelRequestsShareAToken() {
        long allowed = IntStream.range(0, 50).parallel()
                .filter(i -> limiter.tryAcquire("asha").isZero())
                .count();

        assertThat(allowed).isEqualTo(3);
    }

    @Test
    void letsRequestsThroughWhenRedisIsDown() {
        LettuceConnectionFactory nowhere = connectTo("localhost", 1);
        try {
            assertThat(limiterUsing(nowhere).tryAcquire("asha")).isZero();
        } finally {
            nowhere.destroy();
        }
    }

    private RateLimiter limiterUsing(LettuceConnectionFactory factory) {
        InstantSource testTime = () -> now;
        return new RateLimiter(new StringRedisTemplate(factory), limit, testTime.withZone(ZoneOffset.UTC));
    }

    private static LettuceConnectionFactory connectTo(String host, int port) {
        LettuceConnectionFactory factory = new LettuceConnectionFactory(
                new RedisStandaloneConfiguration(host, port),
                LettuceClientConfiguration.builder().commandTimeout(Duration.ofSeconds(2)).build());
        factory.afterPropertiesSet();
        factory.start();
        return factory;
    }
}

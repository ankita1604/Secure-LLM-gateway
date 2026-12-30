package io.github.ankita1604.gateway.access;

import java.time.Clock;
import java.time.Duration;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

import io.github.ankita1604.gateway.GatewayProperties;

/**
 * A token bucket for each caller. The bucket starts full, each request takes one token, and tokens
 * come back at a steady rate. This allows a short burst but holds the average down.
 *
 * <p>The buckets live in Redis, not in memory, so the limit survives a restart and is shared if the
 * gateway runs as several copies.
 */
@Component
public class RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RateLimiter.class);
    private static final RedisScript<Long> TAKE_TOKEN =
            RedisScript.of(new ClassPathResource("scripts/take_token.lua"), Long.class);

    private final StringRedisTemplate redis;
    private final GatewayProperties.RateLimit limit;
    private final Clock clock;

    @Autowired
    public RateLimiter(StringRedisTemplate redis, GatewayProperties properties) {
        this(redis, properties.rateLimit(), Clock.systemUTC());
    }

    RateLimiter(StringRedisTemplate redis, GatewayProperties.RateLimit limit, Clock clock) {
        this.redis = redis;
        this.limit = limit;
        this.clock = clock;
    }

    /**
     * Takes one token if there is one.
     *
     * @return zero if the request may go ahead, otherwise how long until the next token
     */
    public Duration tryAcquire(String caller) {
        try {
            Long waitMillis = redis.execute(TAKE_TOKEN, List.of("rate-limit:" + caller),
                    Integer.toString(limit.burst()), Integer.toString(limit.perMinute()), Long.toString(clock.millis()));
            return Duration.ofMillis(waitMillis);
        } catch (DataAccessException ex) {
            // Fails open: with Redis down, requests are let through. The key check and the prompt guard
            // still apply and the mock model costs nothing. With a paid model, failing closed is safer.
            log.warn("Rate limit skipped, Redis is unavailable: {}", ex.getClass().getSimpleName());
            return Duration.ZERO;
        }
    }
}

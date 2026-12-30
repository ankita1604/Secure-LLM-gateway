package io.github.ankita1604.gateway.access;

import java.time.Duration;
import java.util.Optional;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Runs before every controller and before the body is read: first who is calling, then how often.
 * The key check comes first, so unknown callers cannot use up anyone's limit.
 */
@Component
public class AccessInterceptor implements HandlerInterceptor {

    static final String API_KEY_HEADER = "X-API-Key";

    private final ApiKeys apiKeys;
    private final RateLimiter rateLimiter;

    public AccessInterceptor(ApiKeys apiKeys, RateLimiter rateLimiter) {
        this.apiKeys = apiKeys;
        this.rateLimiter = rateLimiter;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        String key = request.getHeader(API_KEY_HEADER);
        // A missing key and a wrong key get the same reply, so a caller learns nothing from guessing.
        String caller = (key == null ? Optional.<String>empty() : apiKeys.findCaller(key))
                .orElseThrow(AccessInterceptor::unauthorized);

        Duration wait = rateLimiter.tryAcquire(caller);
        if (wait.isPositive()) {
            throw tooManyRequests(wait);
        }
        return true;
    }

    private static ErrorResponseException unauthorized() {
        ErrorResponseException ex = problem(HttpStatus.UNAUTHORIZED, "Send a valid key in the X-API-Key header.");
        ex.getHeaders().set(HttpHeaders.WWW_AUTHENTICATE, "ApiKey");
        return ex;
    }

    private static ErrorResponseException tooManyRequests(Duration wait) {
        // Retry-After is in whole seconds. Rounding up means a caller who waits that long gets through.
        long seconds = wait.plusMillis(999).toSeconds();
        ErrorResponseException ex = problem(HttpStatus.TOO_MANY_REQUESTS, "Too many requests. Try again later.");
        ex.getHeaders().set(HttpHeaders.RETRY_AFTER, Long.toString(seconds));
        return ex;
    }

    private static ErrorResponseException problem(HttpStatus status, String detail) {
        return new ErrorResponseException(status, ProblemDetail.forStatusAndDetail(status, detail), null);
    }
}

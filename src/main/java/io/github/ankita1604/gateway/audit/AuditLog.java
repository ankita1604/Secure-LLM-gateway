package io.github.ankita1604.gateway.audit;

import java.time.Duration;
import java.util.List;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import io.github.ankita1604.gateway.chat.Decision;

/** Writes one row for each chat request. The prompt is stored only as a hash, never as text. */
@Repository
public class AuditLog {

    private final JdbcClient jdbc;
    private final PromptHasher hasher;

    public AuditLog(JdbcClient jdbc, PromptHasher hasher) {
        this.jdbc = jdbc;
        this.hasher = hasher;
    }

    public void record(String prompt, Decision decision, int score, List<String> reasonCodes, Duration latency) {
        jdbc.sql("""
                INSERT INTO audit_log (decision, score, reasons, latency_ms, prompt_hash)
                VALUES (:decision, :score, :reasons, :latencyMs, :promptHash)
                """)
                .param("decision", decision.name())
                .param("score", score)
                .param("reasons", String.join(",", reasonCodes))
                .param("latencyMs", latency.toMillis())
                .param("promptHash", hasher.hash(prompt))
                .update();
    }
}

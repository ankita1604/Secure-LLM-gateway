package io.github.ankita1604.gateway.chat;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import io.github.ankita1604.gateway.GatewayProperties;
import io.github.ankita1604.gateway.audit.AuditLog;
import io.github.ankita1604.gateway.guard.GuardResult;
import io.github.ankita1604.gateway.guard.GuardResult.Reason;
import io.github.ankita1604.gateway.guard.PromptGuard;
import io.github.ankita1604.gateway.model.ModelClient;
import io.github.ankita1604.gateway.pii.MaskedText;
import io.github.ankita1604.gateway.pii.PiiMasker;

/** The path of one prompt: check, mask, ask the model, check the answer, write the audit row, reply. */
@Service
public class ChatService {

    private static final Logger log = LoggerFactory.getLogger(ChatService.class);

    private final PromptGuard guard;
    private final PiiMasker masker;
    private final ModelClient model;
    private final AuditLog auditLog;
    private final int blockScore;

    public ChatService(PromptGuard guard, PiiMasker masker, ModelClient model, AuditLog auditLog,
            GatewayProperties properties) {
        this.guard = guard;
        this.masker = masker;
        this.model = model;
        this.auditLog = auditLog;
        this.blockScore = properties.blockScore();
    }

    public ChatResponse chat(String prompt) {
        long startedAt = System.nanoTime();
        ChatResponse response = decide(prompt);

        // Written before the reply, so no answer leaves the gateway without an audit row.
        auditLog.record(prompt, response.decision(), response.score(),
                response.reasons().stream().map(Reason::code).toList(),
                Duration.ofNanos(System.nanoTime() - startedAt));

        if (response.decision() == Decision.MODEL_FAILED) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "The model did not answer.");
        }
        return response;
    }

    private ChatResponse decide(String prompt) {
        GuardResult promptCheck = guard.check(prompt);
        if (promptCheck.score() >= blockScore) {
            return new ChatResponse(Decision.BLOCKED_PROMPT, null, promptCheck.score(), promptCheck.reasons(), Set.of());
        }

        MaskedText masked = masker.mask(prompt);
        String answer;
        try {
            answer = model.answer(masked.text());
        } catch (RuntimeException ex) {
            // Only the type is logged, because the message of a model error can contain the prompt.
            log.error("Model call failed: {}", ex.getClass().getName());
            return new ChatResponse(Decision.MODEL_FAILED, null, promptCheck.score(), List.of(), masked.found());
        }

        // An answer that carries attack text suggests the model was hijacked, or is passing an attack on.
        GuardResult answerCheck = guard.check(answer);
        if (answerCheck.score() >= blockScore) {
            return new ChatResponse(
                    Decision.BLOCKED_ANSWER, null, answerCheck.score(), answerCheck.reasons(), masked.found());
        }
        return new ChatResponse(Decision.ALLOWED, masker.mask(answer).text(),
                promptCheck.score(), promptCheck.reasons(), masked.found());
    }
}

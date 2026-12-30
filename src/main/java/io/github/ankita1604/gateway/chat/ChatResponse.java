package io.github.ankita1604.gateway.chat;

import java.util.List;
import java.util.Set;

import io.github.ankita1604.gateway.guard.GuardResult.Reason;
import io.github.ankita1604.gateway.pii.PiiType;

/**
 * @param answer  the model's answer, or null when the request was blocked
 * @param score   the score behind the decision
 * @param reasons the rules that matched
 * @param masked  the kinds of personal data hidden from the model
 */
public record ChatResponse(Decision decision, String answer, int score, List<Reason> reasons, Set<PiiType> masked) {
}

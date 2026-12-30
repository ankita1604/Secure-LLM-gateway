package io.github.ankita1604.gateway.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import io.github.ankita1604.gateway.guard.GuardRequest;

public record ChatRequest(
        @NotBlank(message = "must not be blank")
        @Size(max = GuardRequest.MAX_TEXT_LENGTH, message = "must be at most {max} characters")
        String prompt) {
}

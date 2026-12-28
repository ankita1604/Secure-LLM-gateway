package io.github.ankita1604.gateway.guard;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record GuardRequest(
        @NotBlank(message = "must not be blank")
        @Size(max = MAX_TEXT_LENGTH, message = "must be at most {max} characters")
        String text) {

    public static final int MAX_TEXT_LENGTH = 4000;
}

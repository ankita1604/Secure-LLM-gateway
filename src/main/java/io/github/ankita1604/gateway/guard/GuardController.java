package io.github.ankita1604.gateway.guard;

import jakarta.validation.Valid;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/guard")
public class GuardController {

    private final PromptGuard promptGuard;

    public GuardController(PromptGuard promptGuard) {
        this.promptGuard = promptGuard;
    }

    @PostMapping("/check")
    public GuardResult check(@Valid @RequestBody GuardRequest request) {
        return promptGuard.check(request.text());
    }
}

package edu.bluemoon.apartments.web;

import edu.bluemoon.apartments.service.ResidentAssistantService;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/resident/assistant")
public class ResidentAssistantController {
    private final ResidentAssistantService assistantService;

    public ResidentAssistantController(ResidentAssistantService assistantService) {
        this.assistantService = assistantService;
    }

    @PostMapping("/ask")
    public ResponseEntity<AssistantReply> ask(
            @RequestBody AssistantQuestion question,
            HttpSession session) {

        Object userId = session.getAttribute("userId");
        Object userName = session.getAttribute("userName");
        Object userRole = session.getAttribute("userRole");

        if (!(userId instanceof Number id)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new AssistantReply("Please sign in to use the resident assistant."));
        }

        if (!"resident".equalsIgnoreCase(String.valueOf(userRole))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(new AssistantReply("The assistant is available to resident accounts."));
        }

        String answer = assistantService.answer(
                id.longValue(),
                userName == null ? null : userName.toString(),
                question == null ? null : question.message());

        return ResponseEntity.ok(new AssistantReply(answer));
    }

    public record AssistantQuestion(String message) {
    }

    public record AssistantReply(String reply) {
    }
}
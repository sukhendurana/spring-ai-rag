package dev.sukhendu.knowledgeassistant.api;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class ChatController {

    private final ChatClient chatClient;
    public ChatController(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @GetMapping("/ask")
    public Map<String, String> ask(@RequestParam("question") String question) {
        String answer = chatClient.prompt()
                .system("""
                        You are a concise assistant helping a Java developer learn AI engineering.
                        If you are unsure, say so plainly.
                        Provide the answer in a readable format, whether on a chat client or on terminal.
                        """)
                .user(question)
                .call()
                .content();

        return Map.of(
                "question", question,
                "answer", answer,
                "model", "qwen3:4b"
        );
    }
}

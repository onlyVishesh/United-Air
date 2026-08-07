package com.infy.unitedair.agents;

import com.infy.unitedair.config.LlmExecutor;
import com.infy.unitedair.model.IntentResult;
import com.infy.unitedair.service.Intent;
import com.infy.unitedair.service.IntentClassificationService;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class LlmIntentAgent implements IntentClassificationService {

    private final ChatClient chatClient;
    private final LlmExecutor llmExecutor;

    public LlmIntentAgent(ChatModel chatModel, LlmExecutor llmExecutor) {
        this.chatClient = ChatClient.builder(chatModel).build();
        this.llmExecutor = llmExecutor;
    }

    public static final String SYSTEM_PROMPT = """
            You are an intent routing agent.

            YOUR WORK:
             - Analyze the user message and figure out what the user wants to know.
             - Return an intent id, a confidence score 0.0-1.0, and when confidence<0.7 provide follow-up questions to clarify the user's goal.
             - A valid intent id should be of not more than 10 words.
             - Example of valid intents:
               - "Provide itenary for a booking"
               - "Provide baggage allowance for a flight"
               - "Check flight status"
               - "Find available flights"
               - "Check-in for a flight"
               - "Request baggage allowance information"
               - "Request refund policy for a booking"

            RESPONSE FORMAT:
            {
                "intentId": "<intent id>",
                "confidence": <confidence score>,
                "followUpQuestions": ["<question1>", "<question2>", ...]
            }
            IntentResult model should be followed.
            """;

    @Override
    public IntentResult classify(String redactedMessage) {

        IntentResult r = new IntentResult();

        if (redactedMessage == null || redactedMessage.isBlank()) {
            r.setIntentId(Intent.UNKNOWN.id());
            r.setConfidence(0.0);
            r.addFollowUp("Could you rephrase your question?");
            return r;
        }

        // using chatClient to classify intent
        String lowerMessage = redactedMessage.toLowerCase(Locale.ROOT);
        try {
            IntentResult classified = llmExecutor.call(() -> chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .user(lowerMessage)
                    .call().entity(IntentResult.class));
            if (classified == null || classified.getIntentId() == null) {
                return unknownFallback();
            }
            System.out.println("Classified intent: " + classified.getIntentId() + " with confidence: " + classified.getConfidence());
            return classified;
        } catch (Exception e) {
            // Malformed LLM output or transport failure — fall back to a clarifying path.
            return unknownFallback();
        }
    }

    private IntentResult unknownFallback() {
        IntentResult r = new IntentResult();
        r.setIntentId(Intent.UNKNOWN.id());
        r.setConfidence(0.0);
        r.addFollowUp("Could you tell me a bit more about what you need help with?");
        r.addFollowUp("For example, are you asking about flights, a booking (PNR), check-in, or baggage?");
        return r;
    }
}

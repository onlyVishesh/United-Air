package com.infy.unitedair.agents;

import java.util.ArrayList;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.stereotype.Component;

import com.infy.unitedair.config.LlmExecutor;
import com.infy.unitedair.model.AgentResult;
import com.infy.unitedair.model.SynthesisResult;

/**
 * Synthesis agent. Merges the outputs of the Tools agent and the Knowledge
 * (RAG) agent into a single coherent, grounded answer for the user, and
 * produces at least two relevant follow-up questions.
 */
@Component
public class SynthesisAgent {

    static final String SYSTEM_PROMPT = """
            You are UnitedAir AI. You are given findings from up to two specialist agents:
              - Operational findings from live systems (flights, bookings, statuses).
              - Policy knowledge retrieved from the airline knowledge base.

            You will get results of the two previous agents in the following format:
              - Operational findings (from live tools): <toolsResult.getText()>
              - Policy knowledge (from knowledge base): <knowledge.getText()>

            Combine them into a clear, accurate, well-structured answer for the user. Respond professionally like an airline customer service agent.
              - Stay grounded strictly in the provided findings. Do not invent facts or policy.
              - If only one source is present, answer from it.
              - If live tools give NO_RESULT, answer only from the knowledge base.
              - If the knowledge base gives No matching policy found or similar, answer only from the live tools.
              - If both sources give no result, say you couldn't find the information needed to answer.
              - If the findings contradict each other, reconcile them and explain why.
              - DO NOT DISPLAY ANY SENSITIVE DATA.
              - Use markdown formatting for clarity, including headings, bullet points, and tables where appropriate.
              - Reconcile the operational data with the applicable policy when both are present
                (e.g. apply the retrieved refund policy to the retrieved booking's fare class), if you find necessary.

                        If further clarification is needed, then ask for the same. If not, then propose at least two relevant follow-up prompts that are phrased as user commands.
                            - Preferred style: "Show me ...", "Check ...", "Track ...", "Update ..."
                            - Avoid assistant-style phrasing such as "Would you like to ..." or "Do you want to ..."
                            - Do not ask extra follow ups if clarifications are required.
            Answer like a human customer service agent, not like an AI. Use natural language and avoid repeating the original query.

            Respond ONLY as JSON:
            {
              "answer": "<final answer>",
              "followUpQuestions": ["<question 1>", "<question 2>"]
            }
            """;

    private final ChatClient chatClient;
    private final LlmExecutor llmExecutor;

    public SynthesisAgent(ChatModel chatModel, LlmExecutor llmExecutor) {
        this.chatClient = ChatClient.builder(chatModel).build();
        this.llmExecutor = llmExecutor;
    }

    /**
     * Synthesise a final answer from the specialist agent results.
     *
     * @param originalQuery the original user query
     * @param toolsResult   the Tools agent result (may be {@code null} when not
     *                      used)
     * @param knowledge     the Knowledge agent result (may be {@code null} when not
     *                      used)
     * @return the merged answer plus follow-up questions
     */
    public SynthesisResult synthesize(String originalQuery, AgentResult toolsResult, AgentResult knowledge) {
        StringBuilder user = new StringBuilder();
        user.append("User query:\n").append(originalQuery).append("\n\n");

        if (toolsResult != null && toolsResult.getText() != null && !toolsResult.getText().isBlank()) {
            user.append("Operational findings (from live tools):\n")
                    .append(toolsResult.getText()).append("\n\n");
        }
        if (knowledge != null && knowledge.getText() != null && !knowledge.getText().isBlank()) {
            user.append("Policy knowledge (from knowledge base):\n")
                    .append(knowledge.getText()).append("\n\n");
        }

        try {
            final String userPrompt = user.toString();
            SynthesisResult result = llmExecutor.call(() -> chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .user(userPrompt)
                    .call()
                    .entity(SynthesisResult.class));

            if (result == null || result.getAnswer() == null || result.getAnswer().isBlank()) {
                return fallback(toolsResult, knowledge);
            }
            if (result.getFollowUpQuestions() == null || result.getFollowUpQuestions().size() < 2) {
                result.setFollowUpQuestions(defaultFollowUps());
            }
            return result;
        } catch (Exception e) {
            return fallback(toolsResult, knowledge);
        }
    }

    private SynthesisResult fallback(AgentResult toolsResult, AgentResult knowledge) {
        StringBuilder answer = new StringBuilder();
        if (toolsResult != null && toolsResult.getText() != null && !toolsResult.getText().isBlank()) {
            answer.append(toolsResult.getText());
        }
        if (knowledge != null && knowledge.getText() != null && !knowledge.getText().isBlank()) {
            if (answer.length() > 0) {
                answer.append("\n\n");
            }
            answer.append(knowledge.getText());
        }
        SynthesisResult result = new SynthesisResult();
        result.setAnswer(answer.length() == 0
                ? "I couldn't find the information needed to answer that."
                : answer.toString());
        result.setFollowUpQuestions(defaultFollowUps());
        return result;
    }

    private List<String> defaultFollowUps() {
        List<String> qs = new ArrayList<>();
        qs.add("Show me booking details for PNR <PNR>");
        qs.add("Show fare rule details for booking class <CLASS>");
        return qs;
    }
}

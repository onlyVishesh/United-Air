package com.infy.unitedair.agents;

import com.infy.unitedair.config.LlmExecutor;
import com.infy.unitedair.model.AgentResult;
import com.infy.unitedair.model.Citation;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Knowledge (RAG) specialist agent. It performs an explicit
 * {@link VectorStore#similaritySearch(SearchRequest) vectorStore.similaritySearch()}
 * against the MariaDB knowledge base, builds deterministic citations from the
 * retrieved chunks, and asks the LLM to answer strictly from that grounded
 * context.
 */
@Component
public class KnowledgeAgent {

    static final String SYSTEM_PROMPT = """
            You are UnitedAir's policy knowledge agent.

            Answer strictly using the provided knowledge-base context. Cover fare rules,
            baggage, cancellation/refund, check-in, seat and special-service policies.
            If "additional context" from a previous step is provided (e.g. a passenger's
            fare class or route), tailor the policy answer to it.
            If the context does not contain the answer, reply that no matching policy was found.
            Never invent policy, fees, or numbers that are not in the context.
            """;

    private static final double SIMILARITY_THRESHOLD = 0.5;
    private static final int TOP_K = 5;
    private static final int EXCERPT_LENGTH = 200;

    private final ChatClient chatClient;
    private final VectorStore vectorStore;
    private final LlmExecutor llmExecutor;

    public KnowledgeAgent(ChatModel chatModel, VectorStore vectorStore, LlmExecutor llmExecutor) {
        this.vectorStore = vectorStore;
        this.llmExecutor = llmExecutor;
        this.chatClient = ChatClient.builder(chatModel)
                .defaultSystem(SYSTEM_PROMPT)
                .build();
    }

    /**
     * Execute the knowledge agent for a query.
     *
     * @param message      the (PII-redacted) user query
     * @param priorContext optional findings from a previously executed agent (may be {@code null})
     * @return the grounded answer and its KB citations; marked empty when no chunks match
     */
    public AgentResult execute(String message, String priorContext) {
        AgentResult result = new AgentResult("KNOWLEDGE", "");

        String searchQuery = (priorContext == null || priorContext.isBlank())
                ? message
                : message + " " + priorContext;

        List<Document> docs;
        try {
            docs = llmExecutor.call(() -> vectorStore.similaritySearch(
                    SearchRequest.builder()
                            .query(searchQuery)
                            .topK(TOP_K)
                            .similarityThreshold(SIMILARITY_THRESHOLD)
                            .build()));
        } catch (Exception e) {
            // Vector store unavailable or query failure — treat as no match, don't crash the turn.
            result.setEmpty(true);
            return result;
        }

        if (docs == null || docs.isEmpty()) {
            result.setEmpty(true);
            return result;
        }

        result.setCitations(buildCitations(docs));

        String context = docs.stream()
                .map(d -> d.getText() == null ? "" : d.getText())
                .collect(Collectors.joining("\n---\n"));

        StringBuilder user = new StringBuilder();
        user.append("Knowledge-base context:\n").append(context).append("\n\n");
        if (priorContext != null && !priorContext.isBlank()) {
            user.append("Additional context from a previous step:\n").append(priorContext).append("\n\n");
        }
        user.append("Question: ").append(message);

        try {
            String text = llmExecutor.call(() -> chatClient.prompt().user(user.toString()).call().content());
            result.setText(text);
            result.setEmpty(text == null || text.isBlank());
        } catch (Exception e) {
            result.setEmpty(true);
        }
        return result;
    }

    private List<Citation> buildCitations(List<Document> docs) {
        List<Citation> citations = new ArrayList<>();
        for (Document d : docs) {
            Map<String, Object> md = d.getMetadata();
            int page = extractPage(md);
            String source = md.getOrDefault("source", "KB").toString();
            String text = d.getText() == null ? "" : d.getText();
            String excerpt = text.length() > EXCERPT_LENGTH ? text.substring(0, EXCERPT_LENGTH) + "..." : text;
            double score = d.getScore() != null ? d.getScore() : 0.0;
            citations.add(new Citation(page, source, excerpt, score));
        }
        return citations;
    }

    private int extractPage(Map<String, Object> md) {
        Object page = md.get("page");
        if (page == null) {
            page = md.get("page_number");
        }
        if (page instanceof Number number) {
            return number.intValue();
        }
        if (page != null) {
            try {
                return Integer.parseInt(page.toString());
            } catch (NumberFormatException ignored) {
                // fall through to default
            }
        }
        return 1;
    }
}

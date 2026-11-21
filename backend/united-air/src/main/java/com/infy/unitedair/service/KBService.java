package com.infy.unitedair.service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.document.Document;
import org.springframework.ai.model.transformer.KeywordMetadataEnricher;
import org.springframework.ai.model.transformer.SummaryMetadataEnricher;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TextSplitter;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

import com.infy.unitedair.dto.KBDocumentInfo;
import com.infy.unitedair.model.IngestionResult;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;

@Service
public class KBService {

    private final ChatModel chatModel;
    private final VectorStore vectorStore;
    private final KBDocumentRegistry documentRegistry;

    KBService(ChatModel chatModel, VectorStore vectorStore, KBDocumentRegistry documentRegistry) {
        this.chatModel = chatModel;
        this.documentRegistry = documentRegistry;
        this.vectorStore = vectorStore;
    }

    /**
     * Ingests a PDF file, splits it into chunks, enriches each chunk with keywords
     * and summaries, and adds them to the vector store.
     * 
     * @param file
     * @return string indicating success or failure of the ingestion process
     */
    @RateLimiter(name = "embeddingLimiter")
    public IngestionResult ingestPDF(MultipartFile file, String docType, String audience, String version) {

        try {
            long start = System.currentTimeMillis();
            PagePdfDocumentReader pdfReader = new PagePdfDocumentReader(file.getResource());
            List<Document> documents = pdfReader.get();
            TextSplitter textSplitter = new TokenTextSplitter(true);
            List<Document> chunks = textSplitter.apply(documents);

            String fileName = file.getOriginalFilename();
            chunks.forEach(chunk -> {
                chunk.getMetadata().put("source", fileName);
                chunk.getMetadata().put("type", "pdf");
                applyDocMetadata(chunk, docType, audience, version);
            });

            KeywordMetadataEnricher keywordEnricher = KeywordMetadataEnricher.builder(chatModel).keywordCount(5)
                    .build();

            List<Document> enrichedChunks = new ArrayList<>();
            for (Document chunk : chunks) {
                List<Document> single = new ArrayList<>(List.of(chunk));
                // LLM call 1 — KeywordMetadataEnricher adds "excerpt_keywords" to metadata.
                single = keywordEnricher.apply(single);
                // Rate-limit throttle: sleep keeps total LLM calls under ~15/min.
                Thread.sleep(2000);
                enrichedChunks.add(single.get(0));
            }

            vectorStore.add(enrichedChunks);

            long timeMs = System.currentTimeMillis() - start;
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("source", fileName);
            metadata.put("type", "pdf");

            String documentId = registerDocument(fileName, "pdf", docType, audience, version, enrichedChunks);

            return new IngestionResult(documentId, enrichedChunks.size(), timeMs, metadata);

        } catch (Exception e) {
            throw new RuntimeException("Error ingesting PDF (both enrichments): " + e.getMessage(), e);
        }

    }

    /**
     * Ingests a DOCX file, splits it into chunks, enriches each chunk with keywords
     * and summaries, and adds them to the vector store.
     * 
     * @param file
     * @return string indicating success or failure of the ingestion process
     */
    public IngestionResult ingestDOCX(MultipartFile file, String docType, String audience, String version) {
        try {
            long start = System.currentTimeMillis();

            TikaDocumentReader docxReader = new TikaDocumentReader(file.getResource());
            List<Document> documents = docxReader.get();

            // First, try to preserve page boundaries when possible by not using the
            // 'true' constructor variant which was producing very large merges.
            TextSplitter textSplitter = new TokenTextSplitter();
            List<Document> chunks = textSplitter.apply(documents);

            // Assign approximate page numbers to chunks so each chunk can be tied to a page.
            // If the Tika reader provided page-level documents this will be close; otherwise
            // we approximate by character count.
            int charsPerPage = 140; // heuristic
            int cumulative = 0;
            for (Document ch : chunks) {
                String txt = ch.getText() == null ? "" : ch.getText();
                int len = txt.length();
                int pageNum = (cumulative / charsPerPage) + 1;
                ch.getMetadata().put("page", pageNum);
                cumulative += len;
            }

            String fileName = file.getOriginalFilename();
            chunks.forEach(chunk -> {
                chunk.getMetadata().put("source", fileName);
                chunk.getMetadata().put("type", "docx");
                applyDocMetadata(chunk, docType, audience, version);
            });

            KeywordMetadataEnricher keywordEnricher = KeywordMetadataEnricher.builder(chatModel).keywordCount(5)
                    .build();

            SummaryMetadataEnricher summaryEnricher = new SummaryMetadataEnricher(
                    chatModel,
                    List.of(SummaryMetadataEnricher.SummaryType.CURRENT));

            List<Document> enrichedChunks = new ArrayList<>();
            for (Document chunk : chunks) {
                List<Document> single = new ArrayList<>(List.of(chunk));
                // LLM call 1 — KeywordMetadataEnricher adds "excerpt_keywords" to metadata.
                single = keywordEnricher.apply(single);
                // Rate-limit throttle: 4-second sleep keeps total LLM calls under ~15/min.
                Thread.sleep(4000);
                // LLM call 2 — SummaryMetadataEnricher adds "section_summary" to metadata.
                single = summaryEnricher.apply(single);
                // Another 4-second pause before moving to the next chunk.
                Thread.sleep(4000);
                enrichedChunks.add(single.get(0));
            }

            vectorStore.add(enrichedChunks);

            long timeMs = System.currentTimeMillis() - start;
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("source", fileName);
            metadata.put("type", "docx");

            String documentId = registerDocument(fileName, "docx", docType, audience, version, enrichedChunks);

            return new IngestionResult(documentId, enrichedChunks.size(), timeMs, metadata);
        } catch (Exception e) {
            throw new RuntimeException("Error ingesting DOCX (both enrichments): " + e.getMessage(), e);
        }
    }

    /**
     * Ingests a Markdown (.md) file, splits it into token chunks, and stores
     * embeddings in the vector store.
     */
    @RateLimiter(name = "embeddingLimiter")
    public IngestionResult ingestMarkdown(MultipartFile file, String docType, String audience, String version) {
        try {
            long start = System.currentTimeMillis();
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);
            String fileName = file.getOriginalFilename();

            Document doc = new Document(content);
            TextSplitter textSplitter = new TokenTextSplitter();
            List<Document> chunks = textSplitter.apply(List.of(doc));

            int page = 1;
            for (Document chunk : chunks) {
                chunk.getMetadata().put("source", fileName);
                chunk.getMetadata().put("type", "md");
                chunk.getMetadata().put("page_number", page++);
                applyDocMetadata(chunk, docType, audience, version);
            }

            vectorStore.add(chunks);

            long timeMs = System.currentTimeMillis() - start;
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("source", fileName);
            metadata.put("type", "md");

            String documentId = registerDocument(fileName, "md", docType, audience, version, chunks);
            return new IngestionResult(documentId, chunks.size(), timeMs, metadata);
        } catch (Exception e) {
            throw new RuntimeException("Error ingesting Markdown: " + e.getMessage(), e);
        }
    }

    private void applyDocMetadata(Document chunk, String docType, String audience, String version) {
        if (docType != null && !docType.isBlank()) {
            chunk.getMetadata().put("doc_type", docType);
        }
        chunk.getMetadata().put("audience", (audience == null || audience.isBlank()) ? "all" : audience);
        if (version != null && !version.isBlank()) {
            chunk.getMetadata().put("version", version);
        }
    }

    private String registerDocument(String fileName, String fileType, String docType,
                                    String audience, String version, List<Document> chunks) {
        String shortId = UUID.randomUUID().toString().substring(0, 8);
        String base = (docType == null || docType.isBlank()) ? "KB" : docType.toUpperCase();
        String documentId = base + "-" + shortId + (version == null || version.isBlank() ? "" : "-" + version);

        KBDocumentInfo info = new KBDocumentInfo();
        info.setDocumentId(documentId);
        info.setFileName(fileName);
        info.setDocType(docType);
        info.setAudience((audience == null || audience.isBlank()) ? "all" : audience);
        info.setVersion(version);
        info.setChunksCreated(chunks == null ? 0 : chunks.size());
        info.setIngestedAt(Instant.now().toString());
        info.setStatus("ACTIVE");
        documentRegistry.register(info, chunks == null ? List.of() : chunks);
        return documentId;
    }

    /**
     * Remove a document from the KB: purge its vector chunks (best-effort) and
     * drop it from the registry.
     *
     * @return true if the document existed in the registry
     */
    public boolean deleteDocument(String documentId) {
        KBDocumentInfo info = documentRegistry.get(documentId);
        if (info == null) {
            return false;
        }
        try {
            FilterExpressionBuilder b = new FilterExpressionBuilder();
            vectorStore.delete(b.eq("source", info.getFileName()).build());
        } catch (Exception ignored) {
            // Best-effort vector purge; registry removal still proceeds.
        }
        documentRegistry.remove(documentId);
        return true;
    }

}

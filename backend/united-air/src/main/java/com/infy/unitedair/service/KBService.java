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

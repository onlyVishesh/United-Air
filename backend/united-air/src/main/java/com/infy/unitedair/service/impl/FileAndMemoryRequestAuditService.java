package com.infy.unitedair.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.infy.unitedair.model.RequestAuditEntry;
import com.infy.unitedair.service.RequestAuditService;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class FileAndMemoryRequestAuditService implements RequestAuditService {

    private final ConcurrentLinkedDeque<RequestAuditEntry> store = new ConcurrentLinkedDeque<>();
    private final AtomicLong idGen = new AtomicLong(1000);
    private final Path logFile;
    private final ObjectMapper mapper = new ObjectMapper();

    public FileAndMemoryRequestAuditService() {
        try {
            Path logs = Path.of("logs");
            if (!Files.exists(logs)) {
                Files.createDirectories(logs);
            }
            this.logFile = logs.resolve("request-audit.log");
            if (!Files.exists(this.logFile)) {
                Files.createFile(this.logFile);
            }
        } catch (IOException e) {
            throw new RuntimeException("Unable to initialise request audit log file", e);
        }
    }

    @Override
    public RequestAuditEntry record(RequestAuditEntry entry) {
        entry.setId(idGen.incrementAndGet());
        store.addFirst(entry);
        // append as json line
        try (BufferedWriter w = Files.newBufferedWriter(logFile, StandardOpenOption.APPEND)) {
            String line = mapper.writeValueAsString(entry);
            w.write(line);
            w.newLine();
            w.flush();
        } catch (IOException e) {
            // best-effort: do not fail the main flow
        }
        return entry;
    }

    @Override
    public List<RequestAuditEntry> query(String sessionId) {
        List<RequestAuditEntry> out = new ArrayList<>();
        for (RequestAuditEntry e : store) {
            if (sessionId == null || sessionId.isBlank() || sessionId.equals(e.getSessionId())) {
                out.add(e);
            }
        }
        return out;
    }

    @Override
    public int deleteBySessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return 0;
        }
        int before = store.size();
        store.removeIf(e -> sessionId.equals(e.getSessionId()));
        int after = store.size();
        return Math.max(0, before - after);
    }
}

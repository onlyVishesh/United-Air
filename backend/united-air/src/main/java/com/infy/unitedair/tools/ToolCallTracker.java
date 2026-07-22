package com.infy.unitedair.tools;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Thread-scoped tracker that records which tools were invoked during a single
 * agent turn. The Tools agent executes its tool calls synchronously on the
 * calling thread, so a {@link ThreadLocal} accurately captures the tools used
 * for that turn even when agents run concurrently on different threads.
 */
@Component
public class ToolCallTracker {

    private final ThreadLocal<List<String>> calls = ThreadLocal.withInitial(ArrayList::new);

    /** Reset the tracker at the start of an agent turn. */
    public void start() {
        calls.get().clear();
    }

    /** Record a tool invocation by name. */
    public void record(String toolName) {
        calls.get().add(toolName);
    }

    /** Snapshot the tools used so far in this turn. */
    public List<String> snapshot() {
        return new ArrayList<>(calls.get());
    }

    /** Remove the thread-local binding once the turn is complete. */
    public void clear() {
        calls.remove();
    }
}

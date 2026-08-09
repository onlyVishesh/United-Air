package com.infy.unitedair.tools;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ToolCallTrackerTest {

    private final ToolCallTracker tracker = new ToolCallTracker();

    @Test
    void recordsAndSnapshots() {
        tracker.start();
        tracker.record("Tool A");
        tracker.record("Tool B");

        assertThat(tracker.snapshot()).containsExactly("Tool A", "Tool B");
    }

    @Test
    void startClearsPrevious() {
        tracker.record("Tool A");
        tracker.start();
        assertThat(tracker.snapshot()).isEmpty();
    }

    @Test
    void snapshotReturnsCopy() {
        tracker.start();
        tracker.record("Tool A");
        var snap = tracker.snapshot();
        tracker.record("Tool B");
        assertThat(snap).containsExactly("Tool A");
    }

    @Test
    void clearRemovesBinding() {
        tracker.record("Tool A");
        tracker.clear();
        assertThat(tracker.snapshot()).isEmpty();
    }
}

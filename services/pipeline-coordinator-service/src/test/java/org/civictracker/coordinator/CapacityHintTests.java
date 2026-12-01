package org.civictracker.coordinator;

import static org.junit.jupiter.api.Assertions.*;

import org.civictracker.coordinator.run.*;
import org.junit.jupiter.api.Test;

class CapacityHintTests {
  @Test
  void capacityRejectionNeedsAChangedInputRatherThanARetry() {
    assertEquals(RetryHint.DETERMINISTIC, RunPlan.hint(StepKind.ANALYZE, "CAPACITY_REJECTED"));
  }
}

package org.civictracker.coordinator.run;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public sealed interface Progress {
  record Discovered() implements Progress {}

  record Acquired() implements Progress {}

  record Prepared(List<Pin> pins, List<RetainedOriginal> retained) implements Progress {
    public Prepared {
      pins = List.copyOf(pins);
      retained = List.copyOf(retained);
    }

    public Prepared(List<Pin> pins) {
      this(pins, List.of());
    }
  }

  record Analyzed(List<Pin> pins, UUID revisionId, List<RetainedOriginal> retained)
      implements Progress {
    public Analyzed {
      pins = List.copyOf(pins);
      retained = List.copyOf(retained);
      Objects.requireNonNull(revisionId);
    }

    public Analyzed(List<Pin> pins, UUID revision) {
      this(pins, revision, List.of());
    }
  }

  record NoInputs(NoInputReason reason, List<RetainedOriginal> retained) implements Progress {
    public NoInputs {
      Objects.requireNonNull(reason);
      retained = List.copyOf(retained);
    }

    public NoInputs(NoInputReason reason) {
      this(reason, List.of());
    }
  }

  record Skipped(
      String reason, String maintainer, Instant at, List<Pin> pins, List<RetainedOriginal> retained)
      implements Progress {
    public Skipped {
      pins = List.copyOf(pins);
      retained = List.copyOf(retained);
    }

    public Skipped(String reason, String maintainer, Instant at, List<Pin> pins) {
      this(reason, maintainer, at, pins, List.of());
    }
  }
}

package org.civictracker.coordinator.run;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public record StartRun(
    UUID runId,
    String sourceId,
    LocalDate from,
    LocalDate to,
    List<String> committeeIds,
    @JsonInclude(JsonInclude.Include.NON_NULL) DocumentSelection documentSelection,
    @JsonInclude(JsonInclude.Include.NON_EMPTY) List<DeclaredSkip> skips) {
  public StartRun {
    committeeIds = List.copyOf(committeeIds);
    skips = skips == null ? List.of() : List.copyOf(skips);
  }

  public StartRun(UUID id, String source, LocalDate from, LocalDate to, List<String> committees) {
    this(id, source, from, to, committees, null, List.of());
  }

  public Optional<DeclaredSkip> declaredSkip(String id) {
    return skips.stream().filter(s -> s.officialId().equals(id)).findFirst();
  }
}

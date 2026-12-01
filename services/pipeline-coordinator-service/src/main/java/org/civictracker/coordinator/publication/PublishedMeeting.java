package org.civictracker.coordinator.publication;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record PublishedMeeting(
    UUID meetingId,
    String officialId,
    LocalDate date,
    String title,
    Disposition disposition,
    UUID revisionId,
    List<SourceVersion> sources,
    String skipReason,
    org.civictracker.coordinator.run.DocumentSelection documentSelection) {
  public PublishedMeeting(
      UUID meetingId,
      String officialId,
      LocalDate date,
      String title,
      Disposition disposition,
      UUID revisionId,
      List<SourceVersion> sources,
      String skipReason) {
    this(meetingId, officialId, date, title, disposition, revisionId, sources, skipReason, null);
  }

  public PublishedMeeting {
    sources = List.copyOf(sources);
  }
}

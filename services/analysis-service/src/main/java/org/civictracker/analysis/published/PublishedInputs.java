package org.civictracker.analysis.published;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.civictracker.analysis.domain.SavedFindings;

/** Owner data read for one pinned publication, restricted to what its manifest names. */
public final class PublishedInputs {
  private PublishedInputs() {}

  public record SourceRef(UUID documentId, UUID versionId) {}

  /**
   * A manifest meeting. {@code revisionId} is set exactly when the disposition is ANALYZED. {@code
   * skipReason} is the maintainer's stated reason for a SKIPPED meeting, or null.
   */
  public record ManifestMeeting(
      UUID meetingId,
      String officialId,
      LocalDate date,
      String title,
      String disposition,
      UUID revisionId,
      List<SourceRef> sources,
      String skipReason) {
    public ManifestMeeting {
      sources = List.copyOf(sources);
    }
  }

  /**
   * A publication manifest. {@code preparations} maps each ANALYSIS_INPUT version to the one
   * preparation analysis read; a RETAINED_ONLY version has no entry.
   */
  public record Manifest(
      UUID publicationId,
      List<PublicViews.Range> coverage,
      List<ManifestMeeting> meetings,
      Map<SourceRef, UUID> preparations) {
    public Manifest {
      coverage = List.copyOf(coverage);
      meetings = List.copyOf(meetings);
      preparations = Map.copyOf(preparations);
    }
  }

  public record Item(UUID id, String officialItemId, String label) {}

  /** Records' meeting metadata. {@code documentItems} maps a document to its agenda item. */
  public record MeetingRecords(
      UUID meetingId,
      String committeeId,
      String videoUrl,
      String cancellationEvidence,
      List<Item> items,
      Map<UUID, UUID> documentItems) {
    public MeetingRecords {
      items = List.copyOf(items);
      documentItems = Map.copyOf(documentItems);
    }
  }

  /**
   * One pinned byte version. {@code family} is the document's primary source identifier family;
   * {@code itemLabels} maps meeting IDs to the agenda item label the document has there.
   */
  public record Version(
      UUID documentId,
      UUID versionId,
      String title,
      String family,
      String originalUrl,
      String publicationDate,
      Instant firstObservedAt,
      Map<UUID, String> itemLabels) {
    public Version {
      itemLabels = Map.copyOf(itemLabels);
    }
  }

  /** Everything the public pages of one publication are assembled from. */
  public record Collection(
      Manifest manifest,
      Map<UUID, MeetingRecords> meetings,
      Map<UUID, SavedFindings> revisions,
      Map<SourceRef, Version> versions) {
    public Collection {
      for (var meeting : manifest.meetings()) {
        if (!meetings.containsKey(meeting.meetingId())
            || (meeting.revisionId() != null && !revisions.containsKey(meeting.revisionId()))
            || !meeting.sources().stream().allMatch(versions::containsKey)) {
          throw new IllegalArgumentException("Collection is missing manifest data");
        }
      }
      meetings = Map.copyOf(meetings);
      revisions = Map.copyOf(revisions);
      versions = Map.copyOf(versions);
    }
  }
}

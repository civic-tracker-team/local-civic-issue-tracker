package org.civictracker.analysis.published;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Public page contracts for the browser (ADR-0053). Every page names the publication it was read
 * from, so the browser can pin it across related reads. Text fields are untrusted official text
 * and must be rendered as text, never as markup (NFR-02).
 */
public final class PublicViews {
  private PublicViews() {}

  public record Range(LocalDate from, LocalDate to) {}

  /** A date claim as saved: {@code start}/{@code end} keep the source's precision (FR-31). */
  public record DateView(
      String role, String precision, String start, String end, boolean approximate) {}

  /**
   * A pinned record version. {@code originalUrl} is an http(s) portal link or null (FR-07). {@code
   * analyzed} is false for a retained-only original, which analysis did not read.
   */
  public record RecordRef(
      UUID documentId,
      UUID versionId,
      String title,
      String recordType,
      String originalUrl,
      boolean analyzed) {}

  public record MeetingRef(UUID id, LocalDate date, String title) {}

  /** {@code kind} is "pdf" (page, pageLabel) or "html" (itemId, itemLabel). */
  public record LocationView(
      String kind, Integer page, String pageLabel, String itemId, String itemLabel) {}

  /** Exact official text supporting a statement, with a readable source label. */
  public record PassageView(
      RecordRef record, MeetingRef meeting, LocationView location, String label, String text) {}

  /** {@code basis} is SOURCE_STATED or INFERRED; inferred links may be wrong (FR-45). */
  public record IssueLinkView(
      UUID issueId, String issueName, String basis, List<PassageView> passages) {}

  public record DevelopmentView(
      UUID id,
      String description,
      String kind,
      String status,
      DateView displayDate,
      List<DateView> dates,
      MeetingRef meeting,
      List<PassageView> passages,
      List<IssueLinkView> issues) {}

  /** What the published collection covers (FR-43, FR-44). Dates only: no committee claim. */
  public record CollectionView(
      UUID publicationId,
      List<Range> coverage,
      List<String> recordTypes,
      int meetingCount,
      Map<String, Integer> dispositions,
      int recordCount,
      int issueCount) {}

  public record IssueSummaryView(
      UUID id,
      String name,
      int developmentCount,
      int meetingCount,
      int recordCount,
      DateView firstDate,
      DateView latestDate,
      String latestDescription,
      String latestStatus,
      boolean inferredOnly) {}

  public record IssueList(UUID publicationId, List<IssueSummaryView> issues) {}

  public record TimelineEntryView(
      DevelopmentView development,
      DateView displayDate,
      String basis,
      List<PassageView> linkPassages) {}

  /** {@code summary} is the timeline's saved descriptions in order; no model-written text. */
  public record IssuePage(
      UUID publicationId,
      IssueSummaryView issue,
      List<String> summary,
      List<TimelineEntryView> timeline,
      List<RecordRef> records) {}

  public record MeetingSummaryView(
      UUID id,
      String officialId,
      LocalDate date,
      String title,
      String committeeId,
      String disposition,
      String skipReason,
      int developmentCount,
      int recordCount,
      String videoUrl) {}

  public record MeetingList(UUID publicationId, List<MeetingSummaryView> meetings) {}

  public record AgendaItemView(
      UUID id, String officialItemId, String label, List<RecordRef> records) {}

  /**
   * FR-38 at meeting level. {@code status} is RECORDED when the meeting has ACTION developments,
   * UNAVAILABLE when the published sources establish none, and CANCELLED for a cancelled meeting.
   * {@code minutesInCollection} says whether a minutes record is published for the meeting, so an
   * absent outcome is never read as "no action was taken".
   */
  public record OutcomeView(
      String status, List<UUID> developmentIds, boolean minutesInCollection) {}

  public record MeetingPage(
      UUID publicationId,
      MeetingSummaryView meeting,
      String cancellationEvidence,
      List<AgendaItemView> agendaItems,
      List<RecordRef> records,
      List<DevelopmentView> developments,
      OutcomeView outcomes,
      MeetingRef previous,
      MeetingRef next) {}

  public record RecordVersionView(
      UUID versionId,
      String title,
      String recordType,
      String originalUrl,
      String publicationDate,
      Instant firstObservedAt,
      boolean analyzed,
      List<MeetingRef> meetings) {}

  /**
   * One record in the publication. {@code versions} lists only its published versions; {@code
   * developments} are those whose own evidence cites the selected version (FR-37 allows none).
   */
  public record RecordPage(
      UUID publicationId,
      UUID documentId,
      RecordVersionView version,
      List<RecordVersionView> versions,
      List<DevelopmentView> developments) {}
}

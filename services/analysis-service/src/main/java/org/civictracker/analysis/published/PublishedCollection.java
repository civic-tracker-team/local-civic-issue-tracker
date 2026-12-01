package org.civictracker.analysis.published;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeSet;
import java.util.UUID;
import org.civictracker.analysis.domain.Candidates;
import org.civictracker.analysis.domain.FindingKind;
import org.civictracker.analysis.published.PublicViews.*;
import org.civictracker.analysis.published.PublishedInputs.ManifestMeeting;
import org.civictracker.analysis.published.PublishedInputs.SourceRef;
import org.civictracker.analysis.published.PublishedInputs.Version;
import org.civictracker.analysis.views.FindingViews;
import org.civictracker.analysis.views.Passage;

/**
 * The public pages of one publication, assembled once from its pinned inputs (ADR-0050,
 * ADR-0053). Publications are immutable, so an instance can be cached by publication ID. Nothing
 * outside the manifest is reachable: an issue, meeting or record that it doesn't name is absent.
 */
public final class PublishedCollection {
  private static final Comparator<ManifestMeeting> MEETING_ORDER =
      Comparator.comparing(ManifestMeeting::date)
          .thenComparing(m -> Objects.requireNonNullElse(m.officialId(), ""))
          .thenComparing(ManifestMeeting::meetingId);

  private final PublishedInputs.Collection inputs;
  private final List<ManifestMeeting> meetings;
  private final Map<UUID, ManifestMeeting> meetingsById = new LinkedHashMap<>();
  private final Map<UUID, IssuePage> issues = new LinkedHashMap<>();
  private final Map<UUID, List<FindingViews.DevelopmentView>> meetingDevelopments =
      new LinkedHashMap<>();
  private final Map<UUID, List<FindingViews.DevelopmentView>> recordDevelopments =
      new LinkedHashMap<>();

  public PublishedCollection(PublishedInputs.Collection inputs) throws PublicReadProblem {
    this.inputs = inputs;
    meetings = inputs.manifest().meetings().stream().sorted(MEETING_ORDER).toList();
    meetings.forEach(m -> meetingsById.put(m.meetingId(), m));
    // Every view is assembled here, so a publication either serves all its pages or none.
    try {
      var views = new FindingViews(List.copyOf(inputs.revisions().values()));
      for (var meeting : meetings)
        meetingDevelopments.put(
            meeting.meetingId(),
            meeting.revisionId() == null
                ? List.of()
                : views.meetingDevelopments(meeting.meetingId()));
      for (var ref : inputs.versions().keySet())
        recordDevelopments.computeIfAbsent(ref.documentId(), views::recordDevelopments);
      for (var summary : views.issueSummaries())
        issues.put(summary.id(), issuePage(views.issueDetail(summary.id()).orElseThrow()));
    } catch (IllegalArgumentException | IllegalStateException invalid) {
      // T08 rejects saved findings that break its read-side checks; fail the whole publication.
      throw PublicReadProblem.mismatch("Published findings fail the view checks");
    }
  }

  public UUID publicationId() {
    return inputs.manifest().publicationId();
  }

  public CollectionView collection() {
    var types = new TreeSet<String>();
    inputs.versions().values().forEach(v -> types.add(recordType(v)));
    var dispositions = new LinkedHashMap<String, Integer>();
    meetings.forEach(m -> dispositions.merge(m.disposition(), 1, Integer::sum));
    var documents = new LinkedHashSet<UUID>();
    inputs.versions().keySet().forEach(ref -> documents.add(ref.documentId()));
    return new CollectionView(
        publicationId(),
        inputs.manifest().coverage(),
        List.copyOf(types),
        meetings.size(),
        dispositions,
        documents.size(),
        issues.size());
  }

  /** Issues with at least one published development, most recently active first. */
  public IssueList issues() {
    return new IssueList(
        publicationId(), issues.values().stream().map(IssuePage::issue).toList());
  }

  public Optional<IssuePage> issue(UUID issueId) {
    return Optional.ofNullable(issues.get(issueId));
  }

  /** Published meetings, newest first. */
  public MeetingList meetings() {
    return new MeetingList(
        publicationId(), meetings.reversed().stream().map(this::meetingSummary).toList());
  }

  public Optional<MeetingPage> meeting(UUID meetingId) {
    var meeting = meetingsById.get(meetingId);
    if (meeting == null) return Optional.empty();
    var meetingRecords = inputs.meetings().get(meetingId);
    var records = meeting.sources().stream().map(this::recordRef).toList();
    var items = new ArrayList<AgendaItemView>();
    for (var item : meetingRecords.items()) {
      var itemRecords =
          meeting.sources().stream()
              .filter(ref -> item.id().equals(meetingRecords.documentItems().get(ref.documentId())))
              .map(this::recordRef)
              .toList();
      items.add(new AgendaItemView(item.id(), item.officialItemId(), item.label(), itemRecords));
    }
    var developments = meetingDevelopments.get(meetingId);
    int index = meetings.indexOf(meeting);
    return Optional.of(
        new MeetingPage(
            publicationId(),
            meetingSummary(meeting),
            meetingRecords.cancellationEvidence(),
            items,
            records,
            developments.stream().map(this::development).toList(),
            outcomes(meeting, developments),
            index == 0 ? null : meetingRef(meetings.get(index - 1)),
            index == meetings.size() - 1 ? null : meetingRef(meetings.get(index + 1))));
  }

  /**
   * A record by document ID. {@code versionId} selects one of its published versions; when it is
   * null, the version pinned by the latest meeting is shown.
   */
  public Optional<RecordPage> record(UUID documentId, UUID versionId) {
    var pinned = new LinkedHashSet<SourceRef>();
    SourceRef latest = null;
    for (var meeting : meetings)
      for (var ref : meeting.sources())
        if (ref.documentId().equals(documentId)) {
          pinned.add(ref);
          latest = ref;
        }
    if (latest == null) return Optional.empty();
    var selected = versionId == null ? latest : new SourceRef(documentId, versionId);
    if (!pinned.contains(selected)) return Optional.empty();
    var developments =
        recordDevelopments.get(documentId).stream()
            .filter(d -> d.passages().stream().anyMatch(p -> p.versionId().equals(selected.versionId())))
            .map(this::development)
            .toList();
    return Optional.of(
        new RecordPage(
            publicationId(),
            documentId,
            recordVersion(selected),
            pinned.stream().map(this::recordVersion).toList(),
            developments));
  }

  /**
   * FR-38 at meeting level. An ACTION development records this meeting's outcome; an
   * EARLIER_ACTION reports an action taken before the meeting, so it is not this meeting's
   * outcome. Without one, the outcome is unavailable in these sources.
   */
  private OutcomeView outcomes(
      ManifestMeeting meeting, List<FindingViews.DevelopmentView> developments) {
    boolean minutes =
        meeting.sources().stream()
            .map(inputs.versions()::get)
            .anyMatch(v -> recordType(v).toLowerCase(Locale.ROOT).contains("minutes"));
    if (meeting.disposition().equals("CANCELLED"))
      return new OutcomeView("CANCELLED", List.of(), minutes);
    var actions =
        developments.stream()
            .filter(d -> d.kind() == FindingKind.ACTION)
            .map(FindingViews.DevelopmentView::id)
            .toList();
    return new OutcomeView(actions.isEmpty() ? "UNAVAILABLE" : "RECORDED", actions, minutes);
  }

  private IssuePage issuePage(FindingViews.IssueDetail detail) {
    var timeline = new ArrayList<TimelineEntryView>();
    var meetingIds = new LinkedHashSet<UUID>();
    var recordRefs = new LinkedHashMap<UUID, RecordRef>();
    boolean inferredOnly = true;
    for (var entry : detail.timeline()) {
      var development = development(entry.development());
      var links = entry.linkPassages().stream().map(this::passage).toList();
      timeline.add(
          new TimelineEntryView(
              development, date(entry.displayDate()), entry.basis().name(), links));
      meetingIds.add(entry.development().meetingId());
      development.passages().forEach(p -> recordRefs.putIfAbsent(p.record().documentId(), p.record()));
      links.forEach(p -> recordRefs.putIfAbsent(p.record().documentId(), p.record()));
      inferredOnly &= entry.basis() == Candidates.Basis.INFERRED;
    }
    var summary = detail.issue();
    var last = detail.timeline().getLast().development();
    return new IssuePage(
        publicationId(),
        new IssueSummaryView(
            summary.id(),
            summary.name(),
            summary.developmentCount(),
            meetingIds.size(),
            recordRefs.size(),
            date(summary.firstDate()),
            date(summary.latestDate()),
            last.description(),
            last.status().name(),
            inferredOnly),
        detail.summary(),
        timeline,
        List.copyOf(recordRefs.values()));
  }

  private MeetingSummaryView meetingSummary(ManifestMeeting meeting) {
    var records = inputs.meetings().get(meeting.meetingId());
    int developments = meetingDevelopments.get(meeting.meetingId()).size();
    return new MeetingSummaryView(
        meeting.meetingId(),
        meeting.officialId(),
        meeting.date(),
        meeting.title(),
        records.committeeId(),
        meeting.disposition(),
        meeting.skipReason(),
        developments,
        meeting.sources().size(),
        records.videoUrl());
  }

  private DevelopmentView development(FindingViews.DevelopmentView view) {
    return new DevelopmentView(
        view.id(),
        view.description(),
        view.kind().name(),
        view.status().name(),
        date(displayDate(view.dates())),
        view.dates().stream().map(PublishedCollection::date).toList(),
        meetingRef(meetingsById.get(view.meetingId())),
        view.passages().stream().map(this::passage).toList(),
        view.issues().stream()
            .map(
                link ->
                    new IssueLinkView(
                        link.issueId(),
                        link.issueName(),
                        link.basis().name(),
                        link.passages().stream().map(this::passage).toList()))
            .toList());
  }

  /** The timeline date rule of {@code TimelineDates.displayDate}, applied to a view's dates. */
  private static Candidates.DateClaim displayDate(List<Candidates.DateClaim> dates) {
    return dates.stream()
        .filter(d -> d.role() == Candidates.Role.OCCURRENCE)
        .filter(d -> d.precision() != Candidates.Precision.UNKNOWN)
        .findFirst()
        .or(() -> dates.stream().filter(d -> d.role() == Candidates.Role.MEETING).findFirst())
        .orElseThrow();
  }

  private PassageView passage(Passage passage) {
    var record = recordRef(new SourceRef(passage.recordId(), passage.versionId()));
    var meeting = meetingsById.get(passage.meetingId());
    LocationView location;
    String where;
    switch (passage.location()) {
      case Passage.PdfPage pdf -> {
        location = new LocationView("pdf", pdf.page(), pdf.pageLabel(), null, null);
        where = "page " + (pdf.pageLabel() == null ? pdf.page() : pdf.pageLabel());
      }
      case Passage.HtmlItem html -> {
        var label = itemLabel(passage.meetingId(), html.itemId());
        location = new LocationView("html", null, null, html.itemId(), label);
        where = label;
      }
    }
    return new PassageView(
        record,
        meetingRef(meeting),
        location,
        where == null ? record.title() : record.title() + ", " + where,
        passage.text());
  }

  private String itemLabel(UUID meetingId, String officialItemId) {
    if (officialItemId == null) return null;
    return inputs.meetings().get(meetingId).items().stream()
        .filter(i -> officialItemId.equals(i.officialItemId()))
        .map(PublishedInputs.Item::label)
        .filter(Objects::nonNull)
        .findFirst()
        .orElse(null);
  }

  private RecordRef recordRef(SourceRef ref) {
    var version = inputs.versions().get(ref);
    return new RecordRef(
        ref.documentId(),
        ref.versionId(),
        title(version),
        recordType(version),
        version.originalUrl(),
        analyzed(ref));
  }

  private RecordVersionView recordVersion(SourceRef ref) {
    var version = inputs.versions().get(ref);
    return new RecordVersionView(
        ref.versionId(),
        title(version),
        recordType(version),
        version.originalUrl(),
        version.publicationDate(),
        version.firstObservedAt(),
        analyzed(ref),
        meetings.stream()
            .filter(m -> m.sources().contains(ref))
            .map(PublishedCollection::meetingRef)
            .toList());
  }

  /** Whether the manifest pins a preparation of this version, so analysis read it. */
  private boolean analyzed(SourceRef ref) {
    return inputs.manifest().preparations().containsKey(ref);
  }

  private static MeetingRef meetingRef(ManifestMeeting meeting) {
    return new MeetingRef(meeting.meetingId(), meeting.date(), meeting.title());
  }

  private static String title(Version version) {
    return version.title() == null ? "Untitled record" : version.title().strip();
  }

  /** Listed portal documents are typed by their template name; others are attachments (T09). */
  static String recordType(Version version) {
    boolean listed = "document-list".equals(version.family());
    if (listed && version.title() != null) return version.title().strip();
    return listed ? "Record" : "Attachment";
  }

  private static DateView date(Candidates.DateClaim claim) {
    return new DateView(
        claim.role().name(),
        claim.precision().name(),
        claim.start(),
        claim.end(),
        claim.approximate());
  }
}

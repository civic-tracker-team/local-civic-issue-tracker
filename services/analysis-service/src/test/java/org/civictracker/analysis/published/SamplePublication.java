package org.civictracker.analysis.published;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.civictracker.analysis.domain.Candidates.Basis;
import org.civictracker.analysis.domain.Candidates.DateClaim;
import org.civictracker.analysis.domain.Candidates.Precision;
import org.civictracker.analysis.domain.Candidates.Role;
import org.civictracker.analysis.domain.Candidates.Status;
import org.civictracker.analysis.domain.FindingKind;
import org.civictracker.analysis.domain.SavedFindings;
import org.civictracker.analysis.domain.SavedFindings.Association;
import org.civictracker.analysis.domain.SavedFindings.Development;
import org.civictracker.analysis.domain.SavedFindings.EvidenceSpan;
import org.civictracker.analysis.domain.SavedFindings.Issue;

/**
 * A synthetic three-meeting publication served by loopback owners. January and February are
 * analyzed and March was cancelled. January also keeps a retained-only presentation that analysis
 * never read. Analysis holds a second, unpublished January revision whose issue must never appear,
 * and Records holds a minutes version no manifest pins. Each analyzed version has one pinned
 * preparation, which is the one its revisions cite.
 */
final class SamplePublication {
  static UUID id(int n) {
    return new UUID(0x7e, n);
  }

  static final UUID PUB_JAN = id(1), PUB = id(2);
  static final UUID JAN = id(10), FEB = id(11), MAR = id(12);
  static final LocalDate JAN_15 = LocalDate.parse("2026-01-15");
  static final LocalDate FEB_3 = LocalDate.parse("2026-02-03");
  static final LocalDate MAR_5 = LocalDate.parse("2026-03-05");
  static final UUID R_JAN = id(20), R_FEB = id(21), R_UNPUBLISHED = id(22);
  static final UUID AGENDA = id(30), AGENDA_V = id(31);
  static final UUID MINUTES = id(32), MINUTES_V1 = id(33), MINUTES_V2 = id(34);
  static final UUID STAFF = id(35), STAFF_V1 = id(36), STAFF_V2 = id(37);
  static final UUID AGENDA_FEB = id(38), AGENDA_FEB_V = id(39);
  static final UUID ITEM_1 = id(40), ITEM_2 = id(41), ITEM_9 = id(42);
  static final UUID NAV = id(50), PALM = id(51), GHOST = id(52);
  static final UUID D1 = id(60), D2 = id(61), D3 = id(62), D4 = id(63), D_GHOST = id(64);
  static final UUID SLIDES = id(70), SLIDES_V = id(71);

  static final String D1_TEXT = "Council approved the Navigation Center lease.";
  static final String D3_TEXT = "Council had approved Navigation Center funds in December.";

  final OwnerStub coordinator;
  final OwnerStub records;
  final Map<UUID, SavedFindings> revisions = new ConcurrentHashMap<>();

  SamplePublication(OwnerStub coordinator, OwnerStub records) {
    this.coordinator = coordinator;
    this.records = records;
  }

  PublishedSources sources() {
    return new PublishedSources(
        client("coordinator", coordinator), client("records", records), this::revision);
  }

  SavedFindings revision(UUID revisionId) {
    var found = revisions.get(revisionId);
    if (found == null) throw new NoSuchElementException("Unknown analysis revision");
    return found;
  }

  static OwnerClient client(String owner, OwnerStub stub) {
    return new OwnerClient(
        owner,
        java.net.URI.create(stub.baseUrl()),
        java.time.Duration.ofSeconds(5),
        OwnerStub.USER,
        OwnerStub.PASSWORD);
  }

  /** Publishes PUB (all three meetings) as current, with PUB_JAN (January only) before it. */
  SamplePublication install() {
    coordinator.reset();
    records.reset();
    revisions.clear();
    var janEntry =
        meeting(JAN, "J-1", JAN_15, "ANALYZED", R_JAN, source(AGENDA, AGENDA_V),
            source(MINUTES, MINUTES_V1), source(STAFF, STAFF_V1), retained(SLIDES, SLIDES_V));
    var febEntry =
        meeting(FEB, "F-1", FEB_3, "ANALYZED", R_FEB, source(AGENDA_FEB, AGENDA_FEB_V),
            source(STAFF, STAFF_V2));
    var marEntry = meeting(MAR, "M-1", MAR_5, "CANCELLED", null);
    var janOnly = manifest(PUB_JAN, List.of(range("2026-01-01", "2026-01-31")), janEntry);
    var all =
        manifest(PUB, List.of(range("2026-01-01", "2026-03-31")), janEntry, febEntry, marEntry);
    coordinator.put("/internal/v1/publications/" + PUB_JAN, janOnly);
    coordinator.put("/internal/v1/publications/" + PUB, all);
    coordinator.put("/internal/v1/publications/current", all);

    records.put(
        "/internal/v1/meetings/" + JAN,
        meetingRecords(JAN, "https://video.example/jan", null,
            List.of(item(ITEM_1, "item-1", "1. Navigation Center lease"),
                item(ITEM_2, "item-2", "2. Palm Avenue repaving")),
            Map.of(STAFF, ITEM_1, SLIDES, ITEM_2)));
    records.put(
        "/internal/v1/meetings/" + FEB,
        meetingRecords(FEB, "javascript:alert(1)", null,
            List.of(item(ITEM_9, "item-9", "9. Navigation Center funding")),
            Map.of(STAFF, ITEM_9)));
    records.put(
        "/internal/v1/meetings/" + MAR,
        meetingRecords(MAR, null, "Cancelled by public notice", List.of(), Map.of()));

    document(AGENDA, "document-list", JAN, null, AGENDA_V);
    version(AGENDA_V, AGENDA, "Agenda", List.of(
        observation("https://portal.example/old-agenda", false, "2026-01-01T00:00:00Z"),
        observation("https://portal.example/agenda", true, "2026-01-10T00:00:00Z")));
    document(MINUTES, "document-list", JAN, null, MINUTES_V1, MINUTES_V2);
    version(MINUTES_V1, MINUTES, "Minutes", List.of(
        observation("https://portal.example/minutes", true, "2026-01-20T00:00:00Z")));
    version(MINUTES_V2, MINUTES, "Minutes", List.of(
        observation("https://portal.example/minutes-later", true, "2026-04-01T00:00:00Z")));
    document(STAFF, "attachment", JAN, "1. Navigation Center lease", STAFF_V1, STAFF_V2);
    version(STAFF_V1, STAFF, "Staff report", List.of());
    version(STAFF_V2, STAFF, "Staff report (revised)", List.of());
    document(SLIDES, "attachment", JAN, "2. Palm Avenue repaving", SLIDES_V);
    version(SLIDES_V, SLIDES, "Repaving presentation", List.of());
    document(AGENDA_FEB, "document-list", FEB, null, AGENDA_FEB_V);
    version(AGENDA_FEB_V, AGENDA_FEB, "Agenda", List.of(
        observation("https://portal.example/agenda-feb", true, "2026-01-30T00:00:00Z")));

    revisions.put(R_JAN, janRevision(R_JAN, NAV, "Navigation Center", D1, D2));
    revisions.put(R_FEB, febRevision());
    // Saved by analysis but never published: its issue must not be reachable.
    revisions.put(R_UNPUBLISHED, janRevision(R_UNPUBLISHED, GHOST, "Unpublished issue",
        D_GHOST, id(65)));
    return this;
  }

  static SavedFindings janRevision(
      UUID revisionId, UUID issue, String issueName, UUID action, UUID proposal) {
    var minutes = span(MINUTES, MINUTES_V1, 2, 0, "Council approved the lease.\n", pdf(3, "3"));
    // A cited range may cross a page break of one document (ADR-0056).
    var nextPage = span(MINUTES, MINUTES_V1, 3, 0, "The vote was 5-2.\n", pdf(4, "4"));
    var agenda = span(AGENDA, AGENDA_V, 1, 0, "Repave Palm Avenue.\n", pdf(2, null));
    var d1 =
        new Development(action, FindingKind.ACTION, D1_TEXT, Status.RECORDED,
            List.of(day(Role.OCCURRENCE, JAN_15), day(Role.MEETING, JAN_15)),
            List.of(minutes, nextPage));
    var d2 =
        new Development(proposal, FindingKind.PROPOSAL, "Staff proposed repaving Palm Avenue.",
            Status.PROPOSED,
            List.of(day(Role.MEETING, JAN_15),
                new DateClaim(Role.PLANNED, Precision.MONTH, "2026-06", null, false)),
            List.of(agenda));
    return new SavedFindings(revisionId, JAN, "J-1", JAN_15, "City Council", "contract", "profile",
        List.of(d1, d2),
        List.of(new Issue(issue, issueName, false), new Issue(PALM, "Palm Avenue repaving", false)),
        List.of(new Association(action, issue, Basis.SOURCE_STATED, List.of(minutes)),
            new Association(proposal, PALM, Basis.INFERRED, List.of(agenda))));
  }

  static SavedFindings febRevision() {
    var html = new LinkedHashMap<String, Object>();
    html.put("kind", "html");
    html.put("itemId", "item-9");
    html.put("sectionId", null);
    html.put("path", "/div[1]/p[2]");
    var agenda = span(AGENDA_FEB, AGENDA_FEB_V, 0, 0, "Funds were approved in December.\n", html);
    var staff = span(STAFF, STAFF_V2, 0, 0, "The revised lease adds parking.\n", pdf(1, null));
    var d3 =
        new Development(D3, FindingKind.EARLIER_ACTION, D3_TEXT, Status.RECORDED,
            List.of(new DateClaim(Role.OCCURRENCE, Precision.MONTH, "2025-12", null, false),
                day(Role.MEETING, FEB_3)),
            List.of(agenda));
    var d4 =
        new Development(D4, FindingKind.PROPOSAL, "Staff proposed adding parking to the lease.",
            Status.PROPOSED, List.of(day(Role.MEETING, FEB_3)), List.of(staff));
    return new SavedFindings(R_FEB, FEB, "F-1", FEB_3, "City Council", "contract", "profile",
        List.of(d3, d4),
        List.of(new Issue(NAV, "Navigation Center lease", true)),
        List.of(new Association(D3, NAV, Basis.INFERRED, List.of(agenda))));
  }

  static EvidenceSpan span(
      UUID document, UUID version, int unit, int segment, String text, Map<String, Object> at) {
    return new EvidenceSpan(document, version, prep(version), id(91 + unit * 10 + segment), 0,
        text.codePointCount(0, text.length()), text, unit, segment, at);
  }

  static Map<String, Object> pdf(int page, String label) {
    var locator = new LinkedHashMap<String, Object>();
    locator.put("kind", "pdf");
    locator.put("page", page);
    locator.put("pageLabel", label);
    return locator;
  }

  static DateClaim day(Role role, LocalDate date) {
    return new DateClaim(role, Precision.DAY, date.toString(), null, false);
  }

  static Map<String, Object> map(Object... pairs) {
    var map = new LinkedHashMap<String, Object>();
    for (int i = 0; i < pairs.length; i += 2) map.put((String) pairs[i], pairs[i + 1]);
    return map;
  }

  /** The one sealed preparation of a version that analysis read. */
  static UUID prep(UUID version) {
    return new UUID(0x7f, version.getLeastSignificantBits());
  }

  /** An ANALYSIS_INPUT source pinning the preparation its revisions cite. */
  static Map<String, Object> source(UUID document, UUID version) {
    return source(document, version, "ANALYSIS_INPUT", prep(version));
  }

  /** A RETAINED_ONLY original, which analysis did not read. */
  static Map<String, Object> retained(UUID document, UUID version) {
    return source(document, version, "RETAINED_ONLY", null);
  }

  static Map<String, Object> source(UUID document, UUID version, String role, UUID preparation) {
    return map("documentId", document.toString(), "versionId", version.toString(), "role", role,
        "preparationId", preparation == null ? null : preparation.toString());
  }

  static Map<String, Object> range(String from, String to) {
    return map("from", from, "to", to);
  }

  @SafeVarargs
  static Map<String, Object> meeting(
      UUID id, String official, LocalDate date, String disposition, UUID revision,
      Map<String, Object>... sources) {
    return map("meetingId", id.toString(), "officialId", official, "date", date.toString(),
        "title", "City Council", "disposition", disposition,
        "revisionId", revision == null ? null : revision.toString(), "sources", List.of(sources),
        "skipReason", null, "documentSelection", null);
  }

  @SafeVarargs
  static Map<String, Object> manifest(
      UUID id, List<Map<String, Object>> coverage, Map<String, Object>... meetings) {
    return map("publicationId", id.toString(), "runId", id(99).toString(),
        "previousPublicationId", null, "coverage", coverage, "meetings", List.of(meetings));
  }

  static Map<String, Object> item(UUID id, String official, String label) {
    return map("id", id.toString(), "officialItemId", official, "label", label);
  }

  static Map<String, Object> meetingRecords(
      UUID id, String video, String cancellation, List<Map<String, Object>> items,
      Map<UUID, UUID> documentItems) {
    var documents = new ArrayList<Map<String, Object>>();
    documentItems.forEach((document, item) ->
        documents.add(map("documentId", document.toString(), "itemId", item.toString())));
    return map(
        "meeting", map("id", id.toString(), "committeeId", "council", "title", "City Council",
            "videoUrl", video, "cancellationEvidence", cancellation),
        "items", items, "documents", documents);
  }

  void document(UUID id, String family, UUID meeting, String itemLabel, UUID... versions) {
    records.put("/internal/v1/documents/" + id, map(
        "id", id.toString(),
        "sourceIds", List.of(map("meetingId", meeting.toString(), "family", family,
            "value", "x", "primary", true)),
        "contexts", List.of(map("meetingId", meeting.toString(), "itemLabel", itemLabel)),
        "versionIds", java.util.Arrays.stream(versions).map(UUID::toString).toList()));
  }

  void version(UUID id, UUID document, String title, List<Map<String, Object>> observations) {
    records.put("/internal/v1/document-versions/" + id, map(
        "id", id.toString(), "documentId", document.toString(), "title", title,
        "originalFilename", "file.pdf", "firstObservedAt", "2026-01-05T00:00:00Z",
        "sourceUrls", List.of("https://portal.example/fallback/" + id),
        "observations", observations));
  }

  static Map<String, Object> observation(String url, boolean current, String observedAt) {
    return map("sourceUrl", url, "publicationDate", "2026-01-02", "observedAt", observedAt,
        "currentSource", current);
  }
}

package org.civictracker.analysis.published;

import static org.civictracker.analysis.published.SamplePublication.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.civictracker.analysis.published.PublicViews.*;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Page assembly from loopback owners, without Spring or a database. */
class PublishedCollectionTests {
  static OwnerStub coordinator, records;
  SamplePublication sample;

  @BeforeAll
  static void start() throws Exception {
    coordinator = new OwnerStub();
    records = new OwnerStub();
  }

  @AfterAll
  static void stop() {
    coordinator.close();
    records.close();
  }

  @BeforeEach
  void install() {
    sample = new SamplePublication(coordinator, records).install();
  }

  PublishedCollection current() throws Exception {
    var sources = sample.sources();
    return new PublishedCollection(sources.collect(sources.current().orElseThrow()));
  }

  @Test
  void collectionStatesCoverageTypesAndDispositions() throws Exception {
    var view = current().collection();
    assertEquals(PUB, view.publicationId());
    assertEquals(
        List.of(new Range(JAN_15.withDayOfMonth(1), MAR_5.withDayOfMonth(31))), view.coverage());
    assertEquals(List.of("Agenda", "Attachment", "Minutes"), view.recordTypes());
    assertEquals(3, view.meetingCount());
    assertEquals(Map.of("ANALYZED", 2, "CANCELLED", 1), view.dispositions());
    assertEquals(5, view.recordCount(), "a retained-only original is a published record");
    assertEquals(2, view.issueCount());
  }

  @Test
  void onlyManifestRevisionsReachIssuePages() throws Exception {
    var collection = current();
    var ids = collection.issues().issues().stream().map(IssueSummaryView::id).toList();
    assertEquals(List.of(NAV, PALM), ids);
    assertTrue(collection.issue(GHOST).isEmpty(), "an unpublished revision's issue is absent");
    assertFalse(
        records.requested.stream().anyMatch(p -> p.contains(MINUTES_V2.toString())),
        "an unpinned version is never read");
  }

  @Test
  void issueTimelineKeepsDatePrecisionBasisAndPassages() throws Exception {
    var page = current().issue(NAV).orElseThrow();
    assertEquals("Navigation Center lease", page.issue().name(), "named by its latest mention");
    assertEquals(List.of(D3_TEXT, D1_TEXT), page.summary());
    assertEquals(2, page.issue().meetingCount());
    assertFalse(page.issue().inferredOnly());
    var first = page.timeline().getFirst();
    assertEquals(new DateView("OCCURRENCE", "MONTH", "2025-12", null, false), first.displayDate());
    assertEquals("INFERRED", first.basis());
    var passage = first.linkPassages().getFirst();
    assertEquals("html", passage.location().kind());
    assertEquals("Agenda, 9. Navigation Center funding", passage.label());
    assertEquals("Funds were approved in December.\n", passage.text());
    assertEquals("https://portal.example/agenda-feb", passage.record().originalUrl());
    var second = page.timeline().get(1);
    assertEquals("SOURCE_STATED", second.basis());
    assertEquals(
        List.of("Minutes, page 3", "Minutes, page 4"),
        second.development().passages().stream().map(PassageView::label).toList(),
        "a citation that crosses a page break shows each page");
    assertEquals(
        List.of(AGENDA_FEB, MINUTES),
        page.records().stream().map(RecordRef::documentId).toList());

    var palm = current().issue(PALM).orElseThrow();
    assertTrue(palm.issue().inferredOnly(), "every link to this issue was inferred");
    var planned = palm.timeline().getFirst().development().dates();
    assertTrue(planned.contains(new DateView("PLANNED", "MONTH", "2026-06", null, false)));
    assertEquals("MEETING", palm.timeline().getFirst().displayDate().role(),
        "without an occurrence the meeting date is shown as reported or discussed");
  }

  @Test
  void meetingPagesStateOutcomesAtMeetingLevel() throws Exception {
    var collection = current();
    var jan = collection.meeting(JAN).orElseThrow();
    assertEquals(new OutcomeView("RECORDED", List.of(D1), true), jan.outcomes());
    assertEquals("https://video.example/jan", jan.meeting().videoUrl());
    assertEquals(2, jan.agendaItems().size());
    assertEquals(
        List.of(STAFF_V1),
        jan.agendaItems().getFirst().records().stream().map(RecordRef::versionId).toList());
    assertNull(jan.previous());
    assertEquals(FEB, jan.next().id());

    var feb = collection.meeting(FEB).orElseThrow();
    assertEquals(
        new OutcomeView("UNAVAILABLE", List.of(), false),
        feb.outcomes(),
        "an earlier action is reported history, not this meeting's outcome; no minutes");
    assertNull(feb.meeting().videoUrl(), "a script URL is never offered as a link");
    assertEquals(List.of(D3, D4), feb.developments().stream().map(DevelopmentView::id).toList());

    var mar = collection.meeting(MAR).orElseThrow();
    assertEquals("CANCELLED", mar.outcomes().status());
    assertEquals("Cancelled by public notice", mar.cancellationEvidence());
    assertEquals(List.of(), mar.developments());
    assertNull(mar.next());

    assertEquals(
        List.of(MAR, FEB, JAN),
        collection.meetings().meetings().stream().map(MeetingSummaryView::id).toList());
    assertTrue(collection.meeting(UUID.randomUUID()).isEmpty());
  }

  @Test
  void recordPagesShowOnlyPublishedVersions() throws Exception {
    var collection = current();
    var staff = collection.record(STAFF, null).orElseThrow();
    assertEquals(STAFF_V2, staff.version().versionId(), "the latest meeting's pin by default");
    assertEquals(
        List.of(STAFF_V1, STAFF_V2),
        staff.versions().stream().map(RecordVersionView::versionId).toList());
    assertEquals(List.of(D4), staff.developments().stream().map(DevelopmentView::id).toList());

    var earlier = collection.record(STAFF, STAFF_V1).orElseThrow();
    assertEquals(List.of(), earlier.developments(), "an uncited record stays readable (FR-37)");
    assertEquals(List.of(JAN), earlier.version().meetings().stream().map(MeetingRef::id).toList());

    var minutes = collection.record(MINUTES, null).orElseThrow();
    assertEquals(List.of(MINUTES_V1), minutes.versions().stream().map(RecordVersionView::versionId).toList());
    assertEquals("https://portal.example/minutes", minutes.version().originalUrl());
    assertTrue(collection.record(MINUTES, MINUTES_V2).isEmpty(), "unpinned version is absent");
    assertTrue(collection.record(UUID.randomUUID(), null).isEmpty());

    var agenda = collection.record(AGENDA, null).orElseThrow();
    assertEquals(
        "https://portal.example/agenda",
        agenda.version().originalUrl(),
        "the newest current-source observation supplies the portal link");
  }

  @Test
  void retainedOnlyOriginalsAreReadableAndMarkedUnanalyzed() throws Exception {
    var collection = current();
    var slides = collection.record(SLIDES, null).orElseThrow();
    assertFalse(slides.version().analyzed());
    assertEquals(List.of(), slides.developments());
    assertTrue(collection.record(STAFF, null).orElseThrow().version().analyzed());
    var jan = collection.meeting(JAN).orElseThrow();
    var listed =
        jan.agendaItems().get(1).records().stream()
            .collect(java.util.stream.Collectors.toMap(RecordRef::documentId, RecordRef::analyzed));
    assertEquals(Map.of(SLIDES, false), listed);
    assertTrue(
        jan.records().stream()
            .filter(r -> r.documentId().equals(MINUTES))
            .allMatch(RecordRef::analyzed));
  }

  @Test
  void citationOfARetainedOnlyVersionFails() throws Exception {
    assertMismatch(
        meeting(JAN, "J-1", JAN_15, "ANALYZED", R_JAN, source(AGENDA, AGENDA_V),
            retained(MINUTES, MINUTES_V1), source(STAFF, STAFF_V1)));
  }

  @Test
  void citationOfAnotherPreparationFails() throws Exception {
    assertMismatch(
        meeting(JAN, "J-1", JAN_15, "ANALYZED", R_JAN, source(AGENDA, AGENDA_V),
            source(MINUTES, MINUTES_V1, "ANALYSIS_INPUT", id(98)), source(STAFF, STAFF_V1)));
  }

  void assertMismatch(Map<String, Object> janEntry) throws Exception {
    coordinator.put(
        "/internal/v1/publications/current",
        manifest(PUB, List.of(range("2026-01-01", "2026-01-31")), janEntry));
    var sources = sample.sources();
    var manifest = sources.current().orElseThrow();
    assertEquals(
        "PUBLICATION_MISMATCH",
        assertThrows(PublicReadProblem.class, () -> sources.collect(manifest)).code());
  }

  @Test
  void manifestRoleAndPreparationMustAgree() throws Exception {
    for (var bad :
        List.of(
            source(AGENDA, AGENDA_V, "ANALYSIS_INPUT", null),
            source(AGENDA, AGENDA_V, "RETAINED_ONLY", prep(AGENDA_V)),
            source(AGENDA, AGENDA_V, null, prep(AGENDA_V)))) {
      coordinator.put(
          "/internal/v1/publications/current",
          manifest(PUB, List.of(range("2026-01-01", "2026-01-31")),
              meeting(MAR, "M-1", MAR_5, "CANCELLED", null, bad)));
      assertEquals(
          "PUBLICATION_MISMATCH",
          assertThrows(PublicReadProblem.class, () -> sample.sources().current()).code(),
          bad.toString());
    }
    coordinator.put(
        "/internal/v1/publications/current",
        manifest(PUB, List.of(range("2026-01-01", "2026-03-31")),
            meeting(JAN, "J-1", JAN_15, "ANALYZED", R_JAN, source(AGENDA, AGENDA_V)),
            meeting(MAR, "M-1", MAR_5, "CANCELLED", null,
                source(AGENDA, AGENDA_V, "ANALYSIS_INPUT", id(98)))));
    assertThrows(
        PublicReadProblem.class,
        () -> sample.sources().current(),
        "one version pinned to two preparations");
  }

  @Test
  void skippedMeetingKeepsItsReasonPrivate() throws Exception {
    var skipped = meeting(MAR, "M-1", MAR_5, "SKIPPED", null);
    skipped.put("skipReason", "Duplicate of the March 4 listing (C-16)");
    coordinator.put(
        "/internal/v1/publications/current",
        manifest(PUB, List.of(range("2026-03-01", "2026-03-31")), skipped));
    var collection = current();
    var page = collection.meeting(MAR).orElseThrow();
    assertEquals("SKIPPED", page.meeting().disposition());
    assertEquals("UNAVAILABLE", page.outcomes().status());
    // The reason is a maintainer note with internal codes; no public view carries it.
    for (var view : List.<Object>of(page, collection.meetings(), collection.collection()))
      assertFalse(OwnerClient.JSON.writeValueAsString(view).contains("C-16"));
  }

  @Test
  void concurrentReadsReportTheFirstFailureInManifestOrder() throws Exception {
    records.fail("/internal/v1/meetings/" + JAN, 503);
    records.fail("/internal/v1/meetings/" + MAR, 500);
    for (int attempt = 0; attempt < 5; attempt++) {
      var failure = assertThrows(PublicReadProblem.class, this::current);
      assertEquals("PUBLIC_READ_UNAVAILABLE", failure.code());
      assertTrue(failure.getMessage().contains("HTTP 503"), failure.getMessage());
    }
  }

  @Test
  void pinnedPublicationExcludesLaterMeetings() throws Exception {
    var sources = sample.sources();
    var jan = new PublishedCollection(sources.collect(sources.pinned(PUB_JAN).orElseThrow()));
    assertEquals(PUB_JAN, jan.publicationId());
    assertTrue(jan.meeting(FEB).isEmpty());
    assertNull(jan.meeting(JAN).orElseThrow().next());
    assertEquals(
        List.of(D1_TEXT), jan.issue(NAV).orElseThrow().summary(), "February is not published");
    assertTrue(sources.pinned(UUID.randomUUID()).isEmpty());
  }

  @Test
  void citationOutsideTheManifestFailsTheWholePublication() throws Exception {
    var broken =
        manifest(PUB, List.of(range("2026-01-01", "2026-01-31")),
            meeting(JAN, "J-1", JAN_15, "ANALYZED", R_JAN, source(AGENDA, AGENDA_V),
                source(STAFF, STAFF_V1)));
    coordinator.put("/internal/v1/publications/current", broken);
    var sources = sample.sources();
    var manifest = sources.current().orElseThrow();
    var problem = assertThrows(PublicReadProblem.class, () -> sources.collect(manifest));
    assertEquals("PUBLICATION_MISMATCH", problem.code());
  }

  @Test
  void revisionOfAnotherMeetingFails() throws Exception {
    var swapped =
        manifest(PUB, List.of(range("2026-02-01", "2026-02-28")),
            meeting(FEB, "F-1", FEB_3, "ANALYZED", R_JAN, source(AGENDA_FEB, AGENDA_FEB_V)));
    coordinator.put("/internal/v1/publications/current", swapped);
    var sources = sample.sources();
    var manifest = sources.current().orElseThrow();
    assertEquals(
        "PUBLICATION_MISMATCH",
        assertThrows(PublicReadProblem.class, () -> sources.collect(manifest)).code());
  }

  @Test
  void nothingPublishedYetIsDistinct() throws Exception {
    coordinator.remove("/internal/v1/publications/current");
    assertTrue(sample.sources().current().isEmpty());
  }

  @Test
  void webUrlsAcceptOnlyHttpLinks() {
    assertEquals("https://a.example/x", PublishedSources.webUrl(" https://a.example/x "));
    assertEquals("http://a.example/x", PublishedSources.webUrl("http://a.example/x"));
    assertNull(PublishedSources.webUrl("javascript:alert(1)"));
    assertNull(PublishedSources.webUrl("data:text/html,<script>x</script>"));
    assertNull(PublishedSources.webUrl("https://user:pw@a.example/"));
    assertNull(PublishedSources.webUrl("/relative"));
    assertNull(PublishedSources.webUrl("not a url"));
  }
}

package org.civictracker.search.owners;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class PublishedSourcesTests {
  static final UUID A = UUID.randomUUID();
  static final UUID B = UUID.randomUUID();

  @Test
  void anUnpinnedVersionIsSearchedByTitleOnlyAndMayNotBeCited() throws Exception {
    // A sealed preparation in Records, such as one from an abandoned run, is never chosen.
    assertNull(PublishedSources.preparation(null, Set.of(), Set.of(A)));
    assertNull(PublishedSources.preparation(null, Set.of(), Set.of()));
    var cited =
        assertThrows(
            OwnerUnavailable.class, () -> PublishedSources.preparation(null, Set.of(A), Set.of(A)));
    assertEquals("PUBLICATION_MISMATCH", cited.code());
  }

  @Test
  void aPinnedPreparationIsUsedExactlyAndMustAgree() throws Exception {
    assertEquals(B, PublishedSources.preparation(B, Set.of(), Set.of(A, B)));
    assertEquals(B, PublishedSources.preparation(B, Set.of(B), Set.of(A, B)));
    for (var cited : List.of(Set.of(A), Set.of(A, B))) {
      var error =
          assertThrows(
              OwnerUnavailable.class, () -> PublishedSources.preparation(B, cited, Set.of(A, B)));
      assertEquals("PUBLICATION_MISMATCH", error.code());
    }
    var unsealed =
        assertThrows(
            OwnerUnavailable.class, () -> PublishedSources.preparation(B, Set.of(), Set.of(A)));
    assertEquals("PUBLICATION_MISMATCH", unsealed.code());
  }

  @Test
  void aManifestPinningTwoPreparationsForOneVersionIsRejected() {
    var source =
        "{\"documentId\":\"" + A + "\",\"versionId\":\"" + B
            + "\",\"role\":\"ANALYSIS_INPUT\",\"preparationId\":\"";
    var meetings = new StringBuilder();
    for (var preparation : new UUID[] {UUID.randomUUID(), UUID.randomUUID()}) {
      if (!meetings.isEmpty()) meetings.append(',');
      meetings.append("{\"meetingId\":\"").append(UUID.randomUUID())
          .append("\",\"date\":\"2026-10-07\",\"disposition\":\"SKIPPED\",\"sources\":[")
          .append(source).append(preparation).append("\"}]}");
    }
    var json =
        OwnerHttp.JSON.readTree(
            "{\"publicationId\":\"" + B + "\",\"coverage\":[],\"meetings\":[" + meetings + "]}");
    var error = assertThrows(OwnerUnavailable.class, () -> PublishedSources.manifest(json));
    assertEquals("INVALID_MANIFEST", error.code());
  }

  @Test
  void aSourceRoleMustAgreeWithItsPreparation() throws Exception {
    var pin = ",\"preparationId\":\"" + UUID.randomUUID() + "\"";
    assertEquals(
        1, manifestWithSource("\"role\":\"ANALYSIS_INPUT\"" + pin).preparations().size());
    assertEquals(
        0,
        manifestWithSource("\"role\":\"RETAINED_ONLY\",\"preparationId\":null")
            .preparations()
            .size());
    for (var fields :
        List.of(
            "\"role\":\"ANALYSIS_INPUT\"",
            "\"role\":\"ANALYSIS_INPUT\",\"preparationId\":null",
            "\"role\":\"RETAINED_ONLY\"" + pin,
            "\"role\":\"OTHER\"" + pin,
            "\"preparationId\":\"" + UUID.randomUUID() + "\"")) {
      var error = assertThrows(OwnerUnavailable.class, () -> manifestWithSource(fields), fields);
      assertEquals("INVALID_MANIFEST", error.code(), fields);
    }
    var malformed =
        assertThrows(
            OwnerUnavailable.class,
            () -> manifestWithSource("\"role\":\"RETAINED_ONLY\",\"preparationId\":\"x\""));
    assertEquals("OWNER_INVALID_RESPONSE", malformed.code());
  }

  private static Published.Manifest manifestWithSource(String fields) throws OwnerUnavailable {
    var json =
        OwnerHttp.JSON.readTree(
            "{\"publicationId\":\"" + B + "\",\"coverage\":[],\"meetings\":[{\"meetingId\":\""
                + A + "\",\"date\":\"2026-10-07\",\"disposition\":\"SKIPPED\",\"sources\":"
                + "[{\"documentId\":\"" + A + "\",\"versionId\":\"" + B + "\"," + fields + "}]}]}");
    return PublishedSources.manifest(json);
  }

  @Test
  void rejectsAManifestWhoseRevisionDisagreesWithItsDisposition() {
    for (var meeting :
        new String[] {
          "{\"meetingId\":\"" + A + "\",\"date\":\"2026-10-07\",\"disposition\":\"ANALYZED\"}",
          "{\"meetingId\":\"" + A + "\",\"date\":\"2026-10-07\",\"disposition\":\"SKIPPED\","
              + "\"revisionId\":\"" + B + "\"}"
        }) {
      var json =
          OwnerHttp.JSON.readTree(
              "{\"publicationId\":\"" + B + "\",\"coverage\":[],\"meetings\":[" + meeting + "]}");
      var error = assertThrows(OwnerUnavailable.class, () -> PublishedSources.manifest(json));
      assertEquals("INVALID_MANIFEST", error.code());
    }
  }

  @Test
  void labelsPdfPagesAndAgendaItems() {
    var pdf = OwnerHttp.JSON.readTree("{\"kind\":\"pdf\",\"page\":4,\"pageLabel\":\"iv\"}");
    var html = OwnerHttp.JSON.readTree("{\"kind\":\"html\",\"itemId\":\"9\"}");
    assertEquals("Page 4", PublishedSources.location(pdf, Map.of()));
    assertEquals("Budget", PublishedSources.location(html, Map.of("9", "Budget")));
    assertNull(PublishedSources.location(html, Map.of()));
  }

  @Test
  void removesControlCharactersButKeepsLineBreaks() {
    assertEquals("a\tb\nc\rd", Text.clean("a\tb\nc\rd\u0000\u0001\u0002\u007f"));
    assertNull(Text.clean(null));
  }

  @Test
  void ownerBaseUrlsMustBeHttpsOrExplicitLoopback() {
    var timeout = java.time.Duration.ofSeconds(1);
    for (var base :
        new String[] {
          "http://example.invalid", "http://localhost:1", "https://u@example.invalid",
          "https://example.invalid/prefix", "https://example.invalid?x=1"
        }) {
      assertThrows(
          IllegalArgumentException.class,
          () -> new OwnerHttp("records", java.net.URI.create(base), timeout, "u", "p"),
          base);
    }
    new OwnerHttp("records", java.net.URI.create("http://127.0.0.1:1"), timeout, "u", "p");
    new OwnerHttp("records", java.net.URI.create("https://records.invalid"), timeout, "u", "p");
    assertThrows(
        IllegalArgumentException.class,
        () -> new OwnerHttp("records", java.net.URI.create("https://r.invalid"), timeout, "a:b", "p"));
  }
}

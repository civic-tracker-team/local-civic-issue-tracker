package org.civictracker.analysis;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.civictracker.analysis.domain.MeetingInput;

/** Synthetic pages with distinct selected segments and locations. */
final class CrossSectionFixture {
  private CrossSectionFixture() {}

  static MeetingInput input() {
    var units =
        List.of(
            new MeetingInput.Unit(
                3,
                "NATIVE",
                "",
                List.of(
                    segment("Before😀\nCouncil approved\n", 4, true),
                    segment("the bridge plan.\n", 4, true)),
                List.of()),
            new MeetingInput.Unit(
                8,
                "NATIVE",
                "",
                List.of(
                    segment("Unselected alternative", 9, false),
                    segment("Page heading\n", 9, true),
                    segment("and authorized staff.\nAfter", 9, true)),
                List.of()),
            new MeetingInput.Unit(
                13,
                "NATIVE",
                "",
                List.of(segment("Page three\nCompletion note.", 14, true)),
                List.of()));
    var source =
        new MeetingInput.Source(
            UUID.randomUUID(),
            UUID.randomUUID(),
            UUID.randomUUID(),
            "a".repeat(64),
            100,
            UUID.randomUUID(),
            "b".repeat(64),
            List.of(),
            units);
    return new MeetingInput(
        UUID.randomUUID(),
        "synthetic-cross-section",
        LocalDate.of(2026, 1, 15),
        "Synthetic council",
        List.of(source),
        List.of());
  }

  private static MeetingInput.Segment segment(String text, int page, boolean selected) {
    return new MeetingInput.Segment(
        UUID.randomUUID(),
        text,
        "PDF_NATIVE",
        Map.of("kind", "pdf", "page", page, "pageLabel", Integer.toString(page)),
        null,
        selected);
  }

  static String reply() {
    return """
    {"issues":[{"id":"i1","matterType":"PROJECT","name":"Bridge plan","priorIssueId":null}],
    "developments":[{"evidence":[{"firstLine":2,"lastLine":5}],
    "finding":{"kind":"ACTION","actedBy":"CITY_COUNCIL","planned":[]},
    "does":"approve the bridge plan and authorize staff",
    "links":[{"issueId":"i1","basis":"SOURCE_STATED",
    "evidence":[{"firstLine":2,"lastLine":5}]}]}]}
    """;
  }
}

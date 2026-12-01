package org.civictracker.records;

import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.util.List;
import java.util.stream.IntStream;
import org.civictracker.records.domain.AcquisitionData.Format;
import org.civictracker.records.domain.AcquisitionData.Target;
import org.civictracker.records.domain.DocumentSelection;
import org.civictracker.records.portal.primegov.PrimeGovSelection;
import org.junit.jupiter.api.Test;

class PrimeGovSelectionTests {
  @Test
  void syntheticCouncilLayoutUsesTemplatesAndPositionInsteadOfAttachmentTitles() {
    var targets =
        List.of(
            t("document-list", "HTML Packet", null),
            t("document-list", "aGeNdA", null),
            t("document-list", "MINUTES", null),
            t("document-list", "Packet", null),
            t("document-list", "Notice of Cancellation", null),
            t("document-list", "Mini-Packet", null),
            t("attachment-history", "One document", "one"),
            t("attachment-history", "Staff report", "two"),
            t("attachment-history", "Draft minutes", "two"),
            t("attachment-history", "Proclamation", "two"),
            t("attachment-history", null, "three"),
            t("attachment-history", "Agenda", null),
            t("unknown", "Agenda", null));
    assertEquals(
        List.of(1, 2),
        PrimeGovSelection.select(DocumentSelection.AGENDA_MINUTES, targets).selected());
    assertEquals(
        List.of(1, 2, 6, 7, 10),
        PrimeGovSelection.select(DocumentSelection.AGENDA_MINUTES_ITEM_FIRST_DOCUMENTS, targets)
            .selected());
    assertEquals(
        IntStream.range(0, targets.size()).boxed().toList(),
        PrimeGovSelection.select(null, targets).selected());
    assertTrue(PrimeGovSelection.select(null, targets).notes().isEmpty());
    assertEquals(
        List.of(0, 1),
        PrimeGovSelection.select(DocumentSelection.AGENDA_MINUTES, targets.subList(1, 3))
            .selected());
    assertThrows(
        UnsupportedOperationException.class,
        () -> PrimeGovSelection.select(null, targets).selected().clear());
  }

  @Test
  void missingTemplatesAreNotedWithoutGuessingFromTitles() {
    var choice =
        PrimeGovSelection.select(
            DocumentSelection.AGENDA_MINUTES,
            List.of(
                t("document-list", "Amended Agenda", null),
                t("attachment-history", "Minutes", "item")));
    assertTrue(choice.selected().isEmpty());
    assertTrue(choice.notes().contains("SELECTION_WITHOUT_AGENDA"));
    assertTrue(choice.notes().contains("SELECTION_WITHOUT_MINUTES"));
  }

  private static Target t(String family, String title, String item) {
    return new Target(
        family,
        "synthetic",
        URI.create("https://example.invalid/synthetic"),
        Format.PDF,
        item,
        null,
        null,
        null,
        "en",
        title,
        null);
  }
}

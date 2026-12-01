package org.civictracker.records;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.util.List;
import org.civictracker.records.domain.AcquisitionData.Selection;
import org.civictracker.records.portal.primegov.PrimeGovParser;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.databind.ObjectMapper;

class CancellationTitleTests {
  @ParameterizedTest
  @ValueSource(
      strings = {"City Council Meeting \u2013 Cancelled", "City Council Meeting - Cancelled"})
  void cancellationTitlesKeepBothSeparators(String title) throws Exception {
    var json = new ObjectMapper();
    var row = json.createObjectNode();
    row.put("id", "1");
    row.put("committeeId", "1");
    row.put("dateTime", "2026-01-15T18:00:00");
    row.put("title", title);
    row.putArray("documentList");
    var body = json.createArrayNode().add(row);
    var selection =
        new Selection(
            "synthetic", null, LocalDate.of(2026, 1, 15), LocalDate.of(2026, 1, 15), List.of("1"));
    var meeting =
        new PrimeGovParser(json)
            .listing(new ByteArrayInputStream(json.writeValueAsBytes(body)), selection)
            .getFirst();
    assertEquals(title, meeting.cancellationEvidence());
  }
}

package org.civictracker.records;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.util.*;
import org.apache.pdfbox.pdmodel.*;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.civictracker.records.application.OperationProblem;
import org.civictracker.records.domain.PreparationData.*;
import org.civictracker.records.preparation.PdfContentExtractor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.ObjectMapper;

class AmbiguousPageTests {
  @TempDir Path directory;

  static Profile profile(String setting) {
    var json = new ObjectMapper();
    var node =
        (tools.jackson.databind.node.ObjectNode)
            json.valueToTree(PreparationExtractionTests.profile(10000000));
    if (setting != null) node.put("ambiguousPages", setting);
    return json.treeToValue(node, Profile.class);
  }

  Path pdf(String kind) throws Exception {
    Path file = directory.resolve(kind + ".pdf");
    try (var doc = new PDDocument()) {
      var page = new PDPage();
      doc.addPage(page);
      try (var stream = new PDPageContentStream(doc, page)) {
        if (kind.equals("vector")) {
          stream.addRect(40, 100, 100, 100);
          stream.stroke();
        }
        if (kind.equals("overlap") || kind.equals("image"))
          stream.drawImage(
              LosslessFactory.createFromImage(doc, PreparationExtractionTests.raster()),
              40,
              100,
              400,
              500);
        if (!kind.equals("image") && !kind.equals("empty"))
          PreparationExtractionTests.text(stream, "Visible report body", 60, 200);
      }
      doc.save(file.toFile());
    }
    return file;
  }

  @Test
  void vectorBodyCanUseFullPageOcr() throws Exception {
    checkAmbiguous("vector");
  }

  @Test
  void overlappingImageCanUseFullPageOcr() throws Exception {
    checkAmbiguous("overlap");
  }

  void checkAmbiguous(String kind) throws Exception {
    var file = pdf(kind);
    for (String mode : Arrays.asList(null, "FAIL")) {
      try (var extractor = new PdfContentExtractor(file, profile(mode))) {
        assertEquals(
            "PREPARATION_ROUTING_REQUIRED",
            assertThrows(OperationProblem.class, () -> extractor.page(0, null)).code());
      }
    }
    try (var extractor = new PdfContentExtractor(file, profile("FULL_PAGE_OCR"))) {
      var work = extractor.page(0, null);
      assertEquals("OCR", work.nativeUnit().disposition());
      assertEquals(List.of("AMBIGUOUS_PAGE_FULL_OCR"), work.nativeUnit().notes());
      assertEquals(1, work.images().size());
      assertFalse(work.nativeUnit().segments().getFirst().selected());
      assertTrue(work.images().getFirst().locator().image().width() > 100);
      assertEquals(612, work.images().getFirst().locator().width());
      assertEquals(792, work.images().getFirst().locator().height());
      var nativeWork =
          extractor.page(
              0, new Routing(UUID.randomUUID(), 1, Route.NATIVE, List.of(), "Explicit native"));
      assertEquals("NATIVE", nativeWork.nativeUnit().disposition());
      assertTrue(nativeWork.nativeUnit().segments().getFirst().selected());
      assertTrue(nativeWork.images().isEmpty());
    }
  }

  @Test
  void unambiguousResultsDoNotChange() throws Exception {
    for (String kind : List.of("native", "image", "empty")) {
      var file = pdf(kind);
      try (var a = new PdfContentExtractor(file, profile(null));
          var b = new PdfContentExtractor(file, profile("FULL_PAGE_OCR"))) {
        var left = a.page(0, null);
        var right = b.page(0, null);
        assertEquals(left.nativeUnit().disposition(), right.nativeUnit().disposition());
        assertEquals(left.nativeUnit().nativeText(), right.nativeUnit().nativeText());
        assertEquals(left.nativeUnit().notes(), right.nativeUnit().notes());
        assertEquals(
            left.nativeUnit().segments().stream().map(Segment::selected).toList(),
            right.nativeUnit().segments().stream().map(Segment::selected).toList());
        assertEquals(left.images().size(), right.images().size());
        for (int i = 0; i < left.images().size(); i++) {
          assertArrayEquals(left.images().get(i).bytes(), right.images().get(i).bytes());
          assertEquals(left.images().get(i).locator(), right.images().get(i).locator());
        }
      }
    }
  }
}

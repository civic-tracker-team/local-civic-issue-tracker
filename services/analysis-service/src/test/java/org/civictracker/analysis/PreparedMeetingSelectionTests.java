package org.civictracker.analysis;

import static org.junit.jupiter.api.Assertions.*;

import org.civictracker.analysis.application.PriorContext;
import org.civictracker.analysis.configuration.AnalysisRuntime;
import org.civictracker.analysis.records.InputMismatch;
import org.civictracker.analysis.records.PreparedMeetingReader;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

/** Checks frozen selections against synthetic Records receipts. */
class PreparedMeetingSelectionTests {
  private MockEnvironment environment(OperationFixture records) {
    return new MockEnvironment()
        .withProperty("analysis.records.base-url", records.base())
        .withProperty("analysis.records.user", "reader")
        .withProperty("analysis.records.password", "secret")
        .withProperty("analysis.records.timeout-seconds", "2");
  }

  private PreparedMeetingReader.Selection selection(OperationFixture records) {
    return records.command().selection().pinned(PriorContext.Snapshot.empty());
  }

  @Test
  void defaultRuntimeUsesRecordsContentLimitWithoutReducingListPages() throws Exception {
    try (var records = new OperationFixture()) {
      records.restrictContentSize = true;
      var input = new AnalysisRuntime(environment(records)).reader().readPinned(selection(records));
      assertEquals(records.input, input);
      assertEquals(100, records.listPageSize.get());
      assertEquals(20, records.contentPageSize.get());
      assertEquals(0, records.badCredentials.get());
    }
  }

  @Test
  void frozenPreparationMaySelectASubsetOfAcquiredOriginals() throws Exception {
    try (var records = new OperationFixture()) {
      records.extraOriginal = true;
      var input = new AnalysisRuntime(environment(records)).reader().readPinned(selection(records));
      assertEquals(records.input, input);
      assertEquals(1, input.sources().size());
    }
  }

  @Test
  void missingFrozenPreparationIsADeterministicMismatch() {
    try (var records = new OperationFixture()) {
      records.missingPreparation = true;
      var error =
          assertThrows(
              InputMismatch.class,
              () ->
                  new AnalysisRuntime(environment(records))
                      .reader()
                      .readPinned(selection(records)));
      assertEquals("Incomplete selected receipt", error.getMessage());
    }
  }

  @Test
  void runtimeAllowsSeparateConfiguredPageSizes() throws Exception {
    try (var records = new OperationFixture()) {
      var environment =
          environment(records)
              .withProperty("analysis.records.page-size", "7")
              .withProperty("analysis.records.content-page-size", "3");
      assertEquals(
          records.input, new AnalysisRuntime(environment).reader().readPinned(selection(records)));
      assertEquals(7, records.listPageSize.get());
      assertEquals(3, records.contentPageSize.get());
    }
  }
}

package org.civictracker.analysis;

import static org.junit.jupiter.api.Assertions.*;

import org.civictracker.analysis.application.PriorContext;
import org.civictracker.analysis.evaluation.EvaluationCli;
import org.civictracker.analysis.evaluation.EvaluationJson;
import org.civictracker.analysis.model.ModelClient;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.node.ObjectNode;

class EvaluationCliConfigurationTests {
  private ObjectNode configuration() {
    try (var records = new OperationFixture()) {
      var value = EvaluationJson.MAPPER.createObjectNode();
      value.put("recordsBase", records.base());
      value.put("recordsUser", "reader");
      value.put("recordsPasswordEnv", "TEST_RECORDS_PASSWORD");
      value.put("recordsTimeoutSeconds", 2);
      value.put("pageSize", 100);
      value.set(
          "selection",
          EvaluationJson.MAPPER.valueToTree(
              records.command().selection().pinned(PriorContext.Snapshot.empty())));
      value.put("modelBase", "http://127.0.0.1:1");
      value.putNull("modelTokenEnv");
      value.put("modelTimeoutSeconds", 2);
      value.put("modelPath", "synthetic.gguf");
      value.put("modelSha256", "b".repeat(64));
      value.put("runtimeBuild", "synthetic");
      value.put("outputTokens", 100);
      value.put("seed", 1);
      value.set("sampling", EvaluationJson.MAPPER.valueToTree(ModelClient.Sampling.baseline()));
      return value;
    }
  }

  @Test
  void legacyConfigurationDefaultsOnlyTheOptionalContentPageSize() {
    var value = configuration();
    var config = EvaluationCli.readConfiguration(value.toString());
    assertEquals(100, config.pageSize());
    assertEquals(20, config.contentPageSize());
    assertEquals("synthetic.gguf", config.modelPath());
    assertNull(config.modelTokenEnv());
  }

  @Test
  void configuredContentPageSizeIsIndependentOfListSize() {
    var value = configuration();
    value.put("contentPageSize", 7);
    var config = EvaluationCli.readConfiguration(value.toString());
    assertEquals(100, config.pageSize());
    assertEquals(7, config.contentPageSize());
  }

  @Test
  void invalidSizesAndOtherConfigurationErrorsRemainRejected() {
    for (int size : new int[] {0, -1}) {
      var value = configuration();
      value.put("contentPageSize", size);
      var error =
          assertThrows(
              RuntimeException.class, () -> EvaluationCli.readConfiguration(value.toString()));
      assertTrue(error.getMessage().contains("Positive content page size required"));
    }
    var explicitNull = configuration();
    explicitNull.putNull("contentPageSize");
    assertThrows(
        RuntimeException.class, () -> EvaluationCli.readConfiguration(explicitNull.toString()));
    var missingRequired = configuration();
    missingRequired.remove("pageSize");
    assertThrows(
        RuntimeException.class, () -> EvaluationCli.readConfiguration(missingRequired.toString()));
    var unknownField = configuration();
    unknownField.put("unexpected", 1);
    assertThrows(
        RuntimeException.class, () -> EvaluationCli.readConfiguration(unknownField.toString()));
  }
}

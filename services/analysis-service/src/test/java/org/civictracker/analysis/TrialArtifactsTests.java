package org.civictracker.analysis;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.civictracker.analysis.application.TrialArtifacts;
import org.civictracker.analysis.evaluation.EvaluationJson;
import org.civictracker.analysis.persistence.AnalysisRevision.Origin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.node.ObjectNode;

class TrialArtifactsTests {
  @TempDir Path temporary;

  @Test
  void importsBothRevisionThreeAndFourAndPreservesReceiptRevision() throws Exception {
    for (String revision : List.of("grounded-findings-3", "grounded-findings-4")) {
      var folder = fixture(revision);
      var trial = TrialArtifacts.read(folder);
      assertEquals(revision, trial.metadata(Origin.IMPORTED, null, "synthetic").contractRevision());
      assertEquals(1, trial.candidates().developments().size());
      assertEquals(
          "Staff proposes the Elm bridge repair.",
          trial.candidates().evidence().getFirst().source().text());
    }
  }

  @Test
  void rejectsOtherContractRevisions() throws Exception {
    for (String revision : List.of("grounded-findings-2", "grounded-findings-5", "")) {
      var folder = fixture(revision);
      var error = assertThrows(IllegalArgumentException.class, () -> TrialArtifacts.read(folder));
      assertEquals("WRONG_CONTRACT_REVISION", error.getMessage());
    }
  }

  private Path fixture(String revision) throws Exception {
    var folder = Files.createTempDirectory(temporary, "trial-");
    for (String name :
        List.of(
            "receipt.json",
            "input.json",
            "model-input.txt",
            "candidates.json",
            "attempt.json",
            "preflight.json")) {
      try (var stream = getClass().getResourceAsStream("/import-trial/synthetic/" + name)) {
        Files.copy(java.util.Objects.requireNonNull(stream), folder.resolve(name));
      }
    }
    var receipt =
        (ObjectNode)
            EvaluationJson.MAPPER.readTree(Files.readAllBytes(folder.resolve("receipt.json")));
    receipt.put("contractRevision", revision);
    Files.writeString(folder.resolve("receipt.json"), receipt.toString());
    return folder;
  }
}

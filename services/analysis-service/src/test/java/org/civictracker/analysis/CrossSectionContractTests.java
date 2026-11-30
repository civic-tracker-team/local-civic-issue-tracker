package org.civictracker.analysis;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import org.civictracker.analysis.domain.CitationIndex;
import org.civictracker.analysis.evaluation.EvaluationJson;
import org.civictracker.analysis.model.Interpretation;
import org.civictracker.analysis.model.ModelContract;
import org.junit.jupiter.api.Test;

class CrossSectionContractTests {
  @Test
  void acceptsCrossSectionDevelopmentAndLinkWithFirstUnitTrace() {
    var input = CrossSectionFixture.input();
    var result =
        assertInstanceOf(
            Interpretation.Interpreted.class,
            ModelContract.interpret(
                CrossSectionFixture.reply(), CitationIndex.build(input), input));
    assertTrue(result.accepted(), result.problems().toString());
    assertEquals(List.of(), result.problems());
    assertEquals(4, result.candidates().evidence().size());
    var ids = result.candidates().evidence().stream().map(e -> e.id()).toList();
    assertEquals(ids, result.candidates().developments().getFirst().evidenceIds());
    assertEquals(ids, result.candidates().associations().getFirst().evidenceIds());
    assertEquals(
        List.of("U1", "U1"), result.traces().stream().map(Interpretation.Trace::unit).toList());
  }

  @Test
  void renderedMessagesAndSchemaKeepTheirFrozenHashes() {
    var request = ModelContract.request(CitationIndex.build(CrossSectionFixture.input()));
    System.out.println(
        "A2 frozen messages SHA-256 "
            + EvaluationJson.sha256(EvaluationJson.MAPPER.writeValueAsBytes(request.messages())));
    System.out.println(
        "A2 frozen schema SHA-256 "
            + EvaluationJson.sha256(EvaluationJson.MAPPER.writeValueAsBytes(request.schema())));
    assertEquals(
        "bd2ba639d2dc4ed809816a5e65167e29797d3061461e9e2fbae9c32c4c3ba5fa",
        EvaluationJson.sha256(EvaluationJson.MAPPER.writeValueAsBytes(request.messages())));
    assertEquals(
        "8a40d799b1297d49028219de41d78261fa2aa4324fa104ff7bab7b00e08950bf",
        EvaluationJson.sha256(EvaluationJson.MAPPER.writeValueAsBytes(request.schema())));
  }
}

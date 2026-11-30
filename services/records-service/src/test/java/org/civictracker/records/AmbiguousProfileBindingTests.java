package org.civictracker.records;

import static org.junit.jupiter.api.Assertions.*;

import org.civictracker.records.configuration.PreparationSettings;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tools.jackson.databind.ObjectMapper;

class AmbiguousProfileBindingTests {
  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withUserConfiguration(PreparationSettings.class)
          .withPropertyValues(
              "records.preparation.profiles.r2.revision=fixed",
              "records.preparation.profiles.r2.ocr-fingerprint=fixed-ocr");

  @Test
  void fullPageOcrBindsFromProperties() {
    runner
        .withPropertyValues("records.preparation.profiles.r2.ambiguous-pages=FULL_PAGE_OCR")
        .run(context -> {
          assertNull(context.getStartupFailure());
          var profile = context.getBean(PreparationSettings.Settings.class).profiles().get("r2");
          assertEquals(
              "FULL_PAGE_OCR",
              new ObjectMapper().valueToTree(profile).path("ambiguousPages").asText());
        });
  }

  @Test
  void unknownPolicyFailsAtStartup() {
    runner
        .withPropertyValues("records.preparation.profiles.r2.ambiguous-pages=UNKNOWN")
        .run(context -> assertNotNull(context.getStartupFailure()));
  }
}

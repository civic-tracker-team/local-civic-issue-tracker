package org.civictracker.records;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.civictracker.records.application.RecordPreparation;
import org.civictracker.records.domain.Hashes;
import org.civictracker.records.domain.PreparationData.*;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;

class PreparationFingerprintTests {
  static Profile fixed() {
    return new Profile(
        "fixed-revision",
        20,
        10000000,
        10000000,
        200000,
        10000,
        150,
        "fixed-ocr",
        List.of(
            new Routing(
                UUID.fromString("00000000-0000-4000-8000-000000000001"),
                1,
                Route.NATIVE,
                List.of(),
                "fixed route")));
  }

  @Test
  void legacyFingerprintIsStable() {
    var json = new ObjectMapper();
    byte[] bytes = json.writeValueAsBytes(RecordPreparation.specification(fixed()));
    System.out.println(
        "LEGACY_SPECIFICATION=" + new String(bytes, java.nio.charset.StandardCharsets.UTF_8));
    System.out.println("LEGACY_FINGERPRINT=" + Hashes.sha256(bytes));
    assertEquals(
        "34076b20499abed00cf4ef5ce169c8f35ae556b585982bbef3fb39bf43c69fac", Hashes.sha256(bytes));
  }
}

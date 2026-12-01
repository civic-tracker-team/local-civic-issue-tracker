package org.civictracker.coordinator;

import static org.civictracker.coordinator.CoordinatorOwners.id;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import org.civictracker.coordinator.run.DocumentSelection;
import tools.jackson.databind.JsonNode;

/** Models the Records contract and sealed cache; no extraction or inference runs here. */
final class T14CouncilFixture {
  record Document(int ordinal, String family, String title, String item) {}

  static final List<Document> PACKET =
      List.of(
          new Document(0, "document-list", "HTML Packet", null),
          new Document(1, "document-list", "Agenda", null),
          new Document(2, "document-list", "Minutes", null),
          new Document(3, "document-list", "Packet", null),
          new Document(4, "document-list", "Notice of Cancellation", null),
          new Document(5, "document-list", "Mini-Packet", null),
          new Document(6, "attachment-history", "Bridge repair", "item-a"),
          new Document(7, "attachment-history", "Draft minutes", "item-a"),
          new Document(8, "attachment-history", "Park report", "item-b"));

  private final CoordinatorOwners owners;
  private final Map<UUID, UUID> sealed = new ConcurrentHashMap<>();
  final AtomicInteger fakeOcrCalls = new AtomicInteger();
  final List<JsonNode> fakeModelCalls = new CopyOnWriteArrayList<>();
  UUID withoutTemplates;

  T14CouncilFixture(CoordinatorOwners owners) {
    this.owners = owners;
    owners.records.discovery = ignored -> List.of(meeting(1), meeting(2), meeting(3));
    owners.records.originalResults = this::originals;
    owners.records.preparationResults = this::preparations;
    owners.analysis.fakeModel = operation -> fakeModelCalls.add(operation.command.deepCopy());
  }

  private Map<String, Object> meeting(int ordinal) {
    return Map.of(
        "id",
        id(100 + ordinal),
        "source",
        Map.of(
            "officialId",
            "M" + ordinal,
            "localDate",
            "2026-01-0" + ordinal,
            "title",
            "Synthetic council meeting " + ordinal));
  }

  private UUID meetingId(CoordinatorOwners.Operation acquisition) {
    return UUID.fromString(acquisition.command.path("meetingId").asText());
  }

  private List<Document> documents(UUID meeting) {
    return meeting.equals(withoutTemplates) ? List.of(PACKET.get(3)) : PACKET;
  }

  private static UUID reference(String value) {
    return UUID.nameUUIDFromBytes(value.getBytes(StandardCharsets.UTF_8));
  }

  private List<Map<String, Object>> originals(CoordinatorOwners.Operation acquisition) {
    UUID meeting = meetingId(acquisition);
    var results = new ArrayList<Map<String, Object>>();
    for (var doc : documents(meeting)) {
      var source = new LinkedHashMap<String, Object>();
      source.put("family", doc.family());
      source.put("title", doc.title());
      source.put("itemId", doc.item());
      results.add(
          Map.of(
              "id",
              reference(acquisition.id + "/item/" + doc.ordinal()),
              "source",
              source,
              "retained",
              Map.of(
                  "documentId",
                  documentId(meeting, doc.ordinal()),
                  "versionId",
                  versionId(meeting, doc.ordinal()),
                  "artifactId",
                  reference(meeting + "/artifact/" + doc.ordinal()),
                  "sha256",
                  "a".repeat(64),
                  "byteLength",
                  12)));
    }
    return List.copyOf(results);
  }

  private List<Map<String, Object>> preparations(CoordinatorOwners.Operation preparation) {
    var acquisition =
        owners.records.operations.get(
            UUID.fromString(preparation.command.path("acquisitionOperationId").asText()));
    UUID meeting = meetingId(acquisition);
    var selection =
        DocumentSelection.valueOf(preparation.command.path("documentSelection").asText());
    // Fixed expected positions keep this fake independent of the production selection algorithm.
    var selected =
        selection == DocumentSelection.AGENDA_MINUTES ? List.of(1, 2) : List.of(1, 2, 6, 8);
    var originals = originals(acquisition);
    var results = new ArrayList<Map<String, Object>>();
    var documents = documents(meeting);
    for (int index = 0; index < documents.size(); index++) {
      var doc = documents.get(index);
      if (!selected.contains(doc.ordinal())) continue;
      UUID preparationId =
          sealed.computeIfAbsent(
              versionId(meeting, doc.ordinal()),
              version -> {
                fakeOcrCalls.incrementAndGet();
                return UUID.randomUUID();
              });
      results.add(
          Map.of(
              "acquisitionItemId",
              originals.get(index).get("id"),
              "documentId",
              documentId(meeting, doc.ordinal()),
              "versionId",
              versionId(meeting, doc.ordinal()),
              "preparationId",
              preparationId,
              "profileFingerprint",
              "b".repeat(64)));
    }
    return List.copyOf(results);
  }

  static UUID documentId(UUID meeting, int ordinal) {
    return reference(meeting + "/document/" + ordinal);
  }

  static UUID versionId(UUID meeting, int ordinal) {
    return reference(meeting + "/version/" + ordinal);
  }
}

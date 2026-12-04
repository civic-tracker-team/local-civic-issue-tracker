package org.civictracker.analysis.published;

import static org.civictracker.analysis.published.SamplePublication.*;
import static org.junit.jupiter.api.Assertions.*;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.JsonNode;

/** The public routes over HTTP, with loopback coordinator and Records owners. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PublicReadsHttpTests.Config.class)
@Timeout(40)
class PublicReadsHttpTests {
  static final OwnerStub COORDINATOR = owner();
  static final OwnerStub RECORDS = owner();
  static final SamplePublication SAMPLE = new SamplePublication(COORDINATOR, RECORDS);

  static OwnerStub owner() {
    try {
      return new OwnerStub();
    } catch (java.io.IOException error) {
      throw new IllegalStateException(error);
    }
  }

  @TestConfiguration
  static class Config {
    @Bean
    @Primary
    PublishedSources.Revisions sampleRevisions() {
      return SAMPLE::revision;
    }
  }

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    for (var owner : List.of("coordinator", "records")) {
      var stub = owner.equals("coordinator") ? COORDINATOR : RECORDS;
      registry.add("analysis." + owner + ".base-url", stub::baseUrl);
      registry.add("analysis." + owner + ".user", () -> OwnerStub.USER);
      registry.add("analysis." + owner + ".password", () -> OwnerStub.PASSWORD);
      registry.add("analysis." + owner + ".timeout-seconds", () -> "5");
    }
  }

  @AfterAll
  static void closeOwners() {
    COORDINATOR.close();
    RECORDS.close();
  }

  @LocalServerPort int port;
  HttpClient client;

  @BeforeEach
  void open() {
    SAMPLE.install();
    client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
  }

  @AfterEach
  void close() {
    client.close();
  }

  HttpResponse<String> send(String method, String path) throws Exception {
    var request =
        HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path))
            .timeout(Duration.ofSeconds(20))
            .header("Accept", "application/json")
            .method(method, HttpRequest.BodyPublishers.noBody())
            .build();
    return client.send(request, HttpResponse.BodyHandlers.ofString());
  }

  JsonNode json(HttpResponse<String> response) {
    return OwnerStub.JSON.readTree(response.body());
  }

  JsonNode ok(String path) throws Exception {
    var response = send("GET", path);
    assertEquals(200, response.statusCode(), response.body());
    assertEquals("no-store", response.headers().firstValue("Cache-Control").orElseThrow());
    assertTrue(response.headers().firstValue("Set-Cookie").isEmpty(), "no session or cookie");
    return json(response);
  }

  String code(HttpResponse<String> response) {
    return json(response).path("code").asString();
  }

  /** A January-only publication under a new ID, so the service has not built it yet. */
  UUID unbuilt() {
    var fresh = UUID.randomUUID();
    COORDINATOR.put("/internal/v1/publications/" + fresh,
        manifest(fresh, List.of(range("2026-01-01", "2026-01-31")),
            meeting(JAN, "J-1", JAN_15, "ANALYZED", R_JAN, source(AGENDA, AGENDA_V),
                source(MINUTES, MINUTES_V1), source(STAFF, STAFF_V1))));
    return fresh;
  }

  @Test
  void pagesNeedNoIdentityAndNamePublication() throws Exception {
    var collection = ok("/api/v1/collection");
    assertEquals(PUB.toString(), collection.path("publicationId").asString());
    assertEquals(3, collection.path("meetingCount").asInt());

    var issues = ok("/api/v1/issues?publication=" + PUB);
    assertEquals(2, issues.path("issues").size());
    assertEquals(NAV.toString(), issues.path("issues").get(0).path("id").asString());

    var meeting = ok("/api/v1/meetings/" + FEB + "?publication=" + PUB);
    assertEquals("UNAVAILABLE", meeting.path("outcomes").path("status").asString());
    assertTrue(meeting.path("meeting").path("videoUrl").isNull());

    var record = ok("/api/v1/records/" + STAFF + "?version=" + STAFF_V1);
    assertEquals(STAFF_V1.toString(), record.path("version").path("versionId").asString());
    assertEquals(0, record.path("developments").size());

    var issue = ok("/api/v1/issues/" + NAV);
    assertEquals("INFERRED", issue.path("timeline").get(0).path("basis").asString());
  }

  @Test
  void unpublishedDataIsNotFound() throws Exception {
    var ghost = send("GET", "/api/v1/issues/" + GHOST);
    assertEquals(404, ghost.statusCode());
    assertEquals("NOT_PUBLISHED", code(ghost));

    var later = send("GET", "/api/v1/meetings/" + FEB + "?publication=" + PUB_JAN);
    assertEquals(404, later.statusCode(), "a pinned earlier publication hides later meetings");

    var version = send("GET", "/api/v1/records/" + MINUTES + "?version=" + MINUTES_V2);
    assertEquals(404, version.statusCode(), "an unpinned version is not reachable");

    var unknown = send("GET", "/api/v1/collection?publication=" + UUID.randomUUID());
    assertEquals(404, unknown.statusCode());
    assertEquals("PUBLICATION_NOT_FOUND", code(unknown));
  }

  @Test
  void beforeTheFirstPublicationReadsAreUnavailable() throws Exception {
    COORDINATOR.remove("/internal/v1/publications/current");
    var response = send("GET", "/api/v1/collection");
    assertEquals(503, response.statusCode());
    assertEquals("NO_PUBLICATION", code(response));
  }

  @Test
  void onlyTheNamedGetRoutesArePublic() throws Exception {
    assertEquals(404, send("POST", "/api/v1/issues").statusCode());
    assertEquals(404, send("DELETE", "/api/v1/issues/" + NAV).statusCode());
    assertEquals(404, send("GET", "/api/v1/search").statusCode());
    assertEquals(404, send("GET", "/api/v1/").statusCode());
    assertEquals(400, send("GET", "/api/v1/issues/not-a-uuid").statusCode());
    assertEquals(
        401,
        send("GET", "/internal/v1/issues/" + NAV).statusCode(),
        "internal routes keep their identities");
  }

  @Test
  void aPublicationIsAssembledOnceAndFailuresAreNotKept() throws Exception {
    var fresh = unbuilt();
    RECORDS.fail("/internal/v1/meetings/" + JAN, 503);
    var failed = send("GET", "/api/v1/collection?publication=" + fresh);
    assertEquals(503, failed.statusCode());
    assertEquals("PUBLIC_READ_UNAVAILABLE", code(failed));
    assertFalse(failed.body().contains("127.0.0.1"), "owner details stay in the log");

    RECORDS.clearFailures();
    var built = ok("/api/v1/collection?publication=" + fresh);
    assertEquals(fresh.toString(), built.path("publicationId").asString());
    int reads = RECORDS.requested.size();
    ok("/api/v1/meetings/" + JAN + "?publication=" + fresh);
    ok("/api/v1/issues?publication=" + fresh);
    assertEquals(reads, RECORDS.requested.size(), "a built publication is served from memory");
  }

  @Test
  void inconsistentOwnerDataFailsWithoutDetails() throws Exception {
    var fresh = UUID.randomUUID();
    var manifest =
        manifest(fresh, List.of(range("2026-02-01", "2026-02-28")),
            meeting(FEB, "F-1", FEB_3, "ANALYZED", R_JAN, source(AGENDA_FEB, AGENDA_FEB_V)));
    COORDINATOR.put("/internal/v1/publications/current", manifest);
    var response = send("GET", "/api/v1/issues");
    assertEquals(503, response.statusCode());
    assertEquals("PUBLICATION_MISMATCH", code(response));
  }
}

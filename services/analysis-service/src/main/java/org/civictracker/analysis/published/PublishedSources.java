package org.civictracker.analysis.published;

import java.net.URI;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import org.civictracker.analysis.domain.SavedFindings;
import org.civictracker.analysis.published.PublishedInputs.Item;
import org.civictracker.analysis.published.PublishedInputs.Manifest;
import org.civictracker.analysis.published.PublishedInputs.ManifestMeeting;
import org.civictracker.analysis.published.PublishedInputs.MeetingRecords;
import org.civictracker.analysis.published.PublishedInputs.SourceRef;
import org.civictracker.analysis.published.PublishedInputs.Version;
import tools.jackson.databind.JsonNode;

/**
 * Reads one pinned publication. Only the meetings, analysis revisions and document versions the
 * manifest names are read (ADR-0051): records and analysis don't check membership in Release 1,
 * so this restriction is the public pages' membership boundary.
 */
public final class PublishedSources {
  /** Reads a saved revision by ID; analysis reads its own store rather than its HTTP route. */
  @FunctionalInterface
  public interface Revisions {
    SavedFindings read(UUID revisionId);
  }

  /**
   * Owner reads in flight at once while a publication is assembled. Serial reads made the first
   * request for a Release 1 publication take about 40 seconds.
   */
  static final int CONCURRENT_READS = 8;

  /** One owner read. */
  @FunctionalInterface
  private interface Read<K, V> {
    V read(K key) throws PublicReadProblem, InterruptedException;
  }

  private final OwnerClient coordinator;
  private final OwnerClient records;
  private final Revisions revisions;

  public PublishedSources(OwnerClient coordinator, OwnerClient records, Revisions revisions) {
    this.coordinator = coordinator;
    this.records = records;
    this.revisions = revisions;
  }

  /** The current publication's manifest, or empty before the first publication. */
  public Optional<Manifest> current() throws PublicReadProblem, InterruptedException {
    var found = coordinator.find("/internal/v1/publications/current", "NO_PUBLICATION");
    return found.isEmpty() ? Optional.empty() : Optional.of(manifest(found.get()));
  }

  /** The manifest of a publication by ID, or empty when the coordinator doesn't know it. */
  public Optional<Manifest> pinned(UUID publicationId)
      throws PublicReadProblem, InterruptedException {
    var found =
        coordinator.find("/internal/v1/publications/" + publicationId, "PUBLICATION_NOT_FOUND");
    if (found.isEmpty()) return Optional.empty();
    var manifest = manifest(found.get());
    if (!manifest.publicationId().equals(publicationId))
      throw PublicReadProblem.mismatch("Coordinator returned another publication");
    return Optional.of(manifest);
  }

  /** Reads everything the public pages need for exactly this manifest. */
  public PublishedInputs.Collection collect(Manifest manifest)
      throws PublicReadProblem, InterruptedException {
    var saved = new LinkedHashMap<UUID, SavedFindings>();
    var refs = new LinkedHashSet<SourceRef>();
    for (var meeting : manifest.meetings()) {
      if (meeting.revisionId() != null) saved.put(meeting.revisionId(), revision(meeting));
      refs.addAll(meeting.sources());
    }
    for (var revision : saved.values()) {
      var spans = new ArrayList<SavedFindings.EvidenceSpan>();
      revision.developments().forEach(d -> spans.addAll(d.evidence()));
      revision.associations().forEach(a -> spans.addAll(a.evidence()));
      for (var span : spans) {
        var ref = new SourceRef(span.documentId(), span.versionId());
        if (!refs.contains(ref))
          throw PublicReadProblem.mismatch("Revision cites a version outside the manifest");
        // Analysis reads only ANALYSIS_INPUT sources, and exactly the pinned preparation of each.
        var pinned = manifest.preparations().get(ref);
        if (pinned == null)
          throw PublicReadProblem.mismatch("Revision cites a version without a pinned preparation");
        if (!pinned.equals(span.preparationId()))
          throw PublicReadProblem.mismatch("Revision cites another preparation of a version");
      }
    }
    var meetingIds = manifest.meetings().stream().map(ManifestMeeting::meetingId).toList();
    var meetings = readAll(meetingIds, this::meetingRecords);
    var versions = readAll(refs, this::version);
    return new PublishedInputs.Collection(manifest, meetings, saved, versions);
  }

  /**
   * Reads every key, at most {@link #CONCURRENT_READS} at a time, keeping the keys' order. The
   * first failure in key order is the one reported, as it was when reads ran one by one.
   */
  private static <K, V> Map<K, V> readAll(Collection<K> keys, Read<K, V> read)
      throws PublicReadProblem, InterruptedException {
    var permits = new Semaphore(CONCURRENT_READS);
    try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
      var pending = new LinkedHashMap<K, Future<V>>();
      for (var key : keys)
        pending.put(
            key,
            executor.submit(
                () -> {
                  permits.acquire();
                  try {
                    return read.read(key);
                  } finally {
                    permits.release();
                  }
                }));
      var results = new LinkedHashMap<K, V>();
      try {
        for (var entry : pending.entrySet()) results.put(entry.getKey(), entry.getValue().get());
      } catch (ExecutionException failed) {
        executor.shutdownNow();
        switch (failed.getCause()) {
          case PublicReadProblem problem -> throw problem;
          case RuntimeException unexpected -> throw unexpected;
          case Error error -> throw error;
          default -> throw new IllegalStateException(failed.getCause());
        }
      } catch (InterruptedException interrupted) {
        executor.shutdownNow();
        throw interrupted;
      }
      return results;
    }
  }

  static Manifest manifest(JsonNode node) throws PublicReadProblem {
    var coverage = new ArrayList<PublicViews.Range>();
    for (var range : node.path("coverage"))
      coverage.add(new PublicViews.Range(date(range, "from"), date(range, "to")));
    var meetings = new ArrayList<ManifestMeeting>();
    var seen = new HashSet<UUID>();
    var preparations = new HashMap<SourceRef, UUID>();
    for (var meeting : node.path("meetings")) {
      var sources = new ArrayList<SourceRef>();
      for (var source : meeting.path("sources")) {
        var ref = new SourceRef(uuid(source, "documentId"), uuid(source, "versionId"));
        sources.add(ref);
        var stated = source.path("preparationId");
        var pinned =
            stated.isMissingNode() || stated.isNull() ? null : uuid(source, "preparationId");
        var role = text(source, "role");
        if (!(("ANALYSIS_INPUT".equals(role) && pinned != null)
            || ("RETAINED_ONLY".equals(role) && pinned == null)))
          throw PublicReadProblem.mismatch("Manifest source role and preparation disagree");
        if (pinned != null) {
          var earlier = preparations.putIfAbsent(ref, pinned);
          if (earlier != null && !earlier.equals(pinned))
            throw PublicReadProblem.mismatch("Manifest pins two preparations for one version");
        }
      }
      var disposition = text(meeting, "disposition");
      var revision = optionalUuid(meeting, "revisionId");
      var id = uuid(meeting, "meetingId");
      if (!seen.add(id)
          || disposition == null
          || disposition.equals("ANALYZED") != (revision != null))
        throw PublicReadProblem.mismatch("Manifest meeting entry is inconsistent");
      meetings.add(
          new ManifestMeeting(
              id,
              text(meeting, "officialId"),
              date(meeting, "date"),
              clean(text(meeting, "title")),
              disposition,
              revision,
              sources));
    }
    return new Manifest(uuid(node, "publicationId"), coverage, meetings, preparations);
  }

  private MeetingRecords meetingRecords(UUID id) throws PublicReadProblem, InterruptedException {
    var node = records.get("/internal/v1/meetings/" + id);
    var meeting = node.path("meeting");
    if (!id.equals(optionalUuid(meeting, "id")))
      throw PublicReadProblem.mismatch("Records returned another meeting");
    var items = new ArrayList<Item>();
    for (var item : node.path("items")) {
      var itemId = optionalUuid(item, "id");
      if (itemId != null)
        items.add(new Item(itemId, text(item, "officialItemId"), clean(text(item, "label"))));
    }
    var documentItems = new LinkedHashMap<UUID, UUID>();
    for (var document : node.path("documents")) {
      var documentId = optionalUuid(document, "documentId");
      var itemId = optionalUuid(document, "itemId");
      if (documentId != null && itemId != null) documentItems.putIfAbsent(documentId, itemId);
    }
    return new MeetingRecords(
        id,
        text(meeting, "committeeId"),
        webUrl(text(meeting, "videoUrl")),
        clean(text(meeting, "cancellationEvidence")),
        items,
        documentItems);
  }

  private SavedFindings revision(ManifestMeeting meeting) throws PublicReadProblem {
    SavedFindings revision;
    try {
      revision = revisions.read(meeting.revisionId());
    } catch (NoSuchElementException missing) {
      throw PublicReadProblem.mismatch("Manifest names an unknown analysis revision");
    } catch (RuntimeException failure) {
      throw PublicReadProblem.unavailable("Analysis revision could not be read", failure);
    }
    if (!meeting.revisionId().equals(revision.revisionId())
        || !meeting.meetingId().equals(revision.meetingId())
        || !meeting.date().equals(revision.meetingDate()))
      throw PublicReadProblem.mismatch("Analysis revision does not match its manifest meeting");
    return revision;
  }

  private Version version(SourceRef ref) throws PublicReadProblem, InterruptedException {
    var document = records.get("/internal/v1/documents/" + ref.documentId());
    var version = records.get("/internal/v1/document-versions/" + ref.versionId());
    boolean listed = false;
    for (var id : document.path("versionIds"))
      listed |= id.asString().equals(ref.versionId().toString());
    if (!ref.documentId().equals(optionalUuid(document, "id"))
        || !ref.documentId().equals(optionalUuid(version, "documentId"))
        || !ref.versionId().equals(optionalUuid(version, "id"))
        || !listed) throw PublicReadProblem.mismatch("Records version does not match the pin");
    String family = null;
    for (var source : document.path("sourceIds"))
      if (family == null || source.path("primary").asBoolean()) family = text(source, "family");
    var labels = new LinkedHashMap<UUID, String>();
    for (var context : document.path("contexts")) {
      var meeting = optionalUuid(context, "meetingId");
      var label = clean(text(context, "itemLabel"));
      if (meeting != null && label != null) labels.putIfAbsent(meeting, label);
    }
    // The portal link comes from the newest current-source observation of these bytes.
    JsonNode observation = null;
    for (var candidate : version.path("observations")) {
      if (!candidate.path("currentSource").asBoolean()) continue;
      if (observation == null
          || instant(candidate, "observedAt").isAfter(instant(observation, "observedAt")))
        observation = candidate;
    }
    String url = observation == null ? null : webUrl(text(observation, "sourceUrl"));
    if (url == null)
      for (var candidate : version.path("sourceUrls"))
        if (url == null) url = webUrl(candidate.isString() ? candidate.asString() : null);
    var title = text(version, "title");
    if (title == null) title = text(version, "originalFilename");
    return new Version(
        ref.documentId(),
        ref.versionId(),
        clean(title),
        family,
        url,
        observation == null ? null : text(observation, "publicationDate"),
        optionalInstant(version, "firstObservedAt"),
        labels);
  }

  /**
   * An official link the browser may follow: absolute http or https with a host and no user
   * information. Anything else, such as a {@code javascript:} URL, is dropped (NFR-02).
   */
  static String webUrl(String value) {
    if (value == null || value.isBlank()) return null;
    try {
      var uri = new URI(value.strip());
      var scheme = uri.getScheme();
      if (scheme == null
          || !(scheme.equalsIgnoreCase("https") || scheme.equalsIgnoreCase("http"))
          || uri.getHost() == null
          || uri.getRawUserInfo() != null) return null;
      return uri.toString();
    } catch (java.net.URISyntaxException invalid) {
      return null;
    }
  }

  /** Removes control characters other than tab and line breaks from untrusted text. */
  static String clean(String value) {
    if (value == null) return null;
    var out = new StringBuilder(value.length());
    value
        .codePoints()
        .filter(c -> c == '\t' || c == '\n' || c == '\r' || !(c < 0x20 || c == 0x7f))
        .forEach(out::appendCodePoint);
    var cleaned = out.toString();
    return cleaned.isBlank() ? null : cleaned;
  }

  static String text(JsonNode node, String field) {
    var value = node.path(field);
    return value.isString() ? value.asString() : null;
  }

  private static UUID optionalUuid(JsonNode node, String field) {
    var value = text(node, field);
    try {
      return value == null ? null : UUID.fromString(value);
    } catch (IllegalArgumentException invalid) {
      return null;
    }
  }

  private static UUID uuid(JsonNode node, String field) throws PublicReadProblem {
    var value = optionalUuid(node, field);
    if (value == null) throw PublicReadProblem.mismatch("Missing identifier " + field);
    return value;
  }

  private static LocalDate date(JsonNode node, String field) throws PublicReadProblem {
    try {
      return LocalDate.parse(text(node, field));
    } catch (RuntimeException invalid) {
      throw PublicReadProblem.mismatch("Missing date " + field);
    }
  }

  private static Instant optionalInstant(JsonNode node, String field) {
    try {
      var value = text(node, field);
      return value == null ? null : Instant.parse(value);
    } catch (RuntimeException invalid) {
      return null;
    }
  }

  private static Instant instant(JsonNode node, String field) {
    var value = optionalInstant(node, field);
    return value == null ? Instant.MIN : value;
  }
}

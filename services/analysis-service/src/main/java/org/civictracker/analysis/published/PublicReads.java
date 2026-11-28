package org.civictracker.analysis.published;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Resolves the publication a public request reads. Without a pinned ID it asks the coordinator
 * for the current one. Assembled collections are kept by publication ID, since published
 * manifests are immutable; a failed build is not kept, so the next request tries again.
 */
public final class PublicReads {
  static final int CACHED_PUBLICATIONS = 3;

  private final Supplier<PublishedSources> sources;
  private final Object buildLock = new Object();
  private final Map<UUID, PublishedCollection> cache =
      new LinkedHashMap<>(4, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<UUID, PublishedCollection> eldest) {
          return size() > CACHED_PUBLICATIONS;
        }
      };

  /** {@code sources} is asked for lazily, so an unconfigured service still starts. */
  public PublicReads(Supplier<PublishedSources> sources) {
    this.sources = sources;
  }

  /** The pinned publication, or the current one when {@code publicationId} is null. */
  public PublishedCollection read(UUID publicationId)
      throws PublicReadProblem, InterruptedException {
    if (publicationId != null) {
      var cached = cached(publicationId);
      if (cached != null) return cached;
    }
    var owners = owners();
    var manifest =
        publicationId == null
            ? owners.current().orElseThrow(PublicReadProblem::noPublication)
            : owners.pinned(publicationId).orElseThrow(PublicReadProblem::unknownPublication);
    var cached = cached(manifest.publicationId());
    if (cached != null) return cached;
    // One build at a time: concurrent first requests for a new publication share its result.
    synchronized (buildLock) {
      cached = cached(manifest.publicationId());
      if (cached != null) return cached;
      var built = new PublishedCollection(owners.collect(manifest));
      synchronized (cache) {
        cache.put(built.publicationId(), built);
      }
      return built;
    }
  }

  private PublishedCollection cached(UUID publicationId) {
    synchronized (cache) {
      return cache.get(publicationId);
    }
  }

  private PublishedSources owners() throws PublicReadProblem {
    try {
      return sources.get();
    } catch (IllegalArgumentException | IllegalStateException unconfigured) {
      throw PublicReadProblem.unconfigured();
    }
  }
}

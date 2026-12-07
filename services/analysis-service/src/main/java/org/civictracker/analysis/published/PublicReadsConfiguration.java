package org.civictracker.analysis.published;

import java.net.URI;
import java.time.Duration;
import org.civictracker.analysis.application.FindingsStore;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * Wires the public read routes. Owner clients are created on the first public request, so the
 * service starts without coordinator settings and answers 503 until they are configured.
 */
@Configuration
public class PublicReadsConfiguration {
  @Bean
  @ConditionalOnMissingBean(PublishedSources.Revisions.class)
  PublishedSources.Revisions publishedRevisions(FindingsStore findings) {
    return findings::read;
  }

  @Bean
  PublicReads publicReads(Environment environment, PublishedSources.Revisions revisions) {
    var owners = new Object() {
      private PublishedSources sources;

      synchronized PublishedSources get() {
        if (sources == null)
          sources =
              new PublishedSources(
                  client(environment, "coordinator"), client(environment, "records"), revisions);
        return sources;
      }
    };
    return new PublicReads(owners::get);
  }

  /** Reads {@code analysis.<owner>.base-url}, {@code .user}, {@code .password} and the timeout. */
  static OwnerClient client(Environment environment, String owner) {
    String prefix = "analysis." + owner + ".";
    String base = environment.getProperty(prefix + "base-url");
    String user = environment.getProperty(prefix + "user");
    String password = environment.getProperty(prefix + "password");
    String timeout = environment.getProperty(prefix + "timeout-seconds");
    if (base == null || base.isBlank() || timeout == null || timeout.isBlank())
      throw new IllegalStateException("Missing " + owner + " settings for public reads");
    return new OwnerClient(
        owner, URI.create(base), Duration.ofSeconds(Long.parseLong(timeout)), user, password);
  }
}

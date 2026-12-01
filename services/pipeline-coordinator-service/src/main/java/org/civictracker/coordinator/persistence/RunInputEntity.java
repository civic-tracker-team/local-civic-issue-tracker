package org.civictracker.coordinator.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.util.UUID;
import org.civictracker.coordinator.publication.SourceRole;

@Entity
@Table(name = "run_input", schema = "coordinator")
public class RunInputEntity
    implements org.springframework.data.domain.Persistable<RunInputEntity.Key> {
  @Embeddable
  public record Key(UUID runId, int ordinal, UUID acquisitionItemId)
      implements java.io.Serializable {}

  @EmbeddedId public Key id;
  @Transient private boolean fresh = true;

  @Override
  public Key getId() {
    return id;
  }

  @Override
  public boolean isNew() {
    return fresh;
  }

  @PostLoad
  @PostPersist
  void persisted() {
    fresh = false;
  }

  public UUID documentId;
  public int inputOrder;
  public UUID versionId;
  public UUID artifactId;

  @Column(length = 64)
  public String sha256;

  public long byteLength;

  @Enumerated(EnumType.STRING)
  public SourceRole role;

  public UUID preparationId;

  @Column(length = 64)
  public String profileFingerprint;
}

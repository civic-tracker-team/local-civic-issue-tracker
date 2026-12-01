package org.civictracker.coordinator.run;

import java.util.UUID;

public record RetainedOriginal(
    UUID acquisitionItemId,
    UUID documentId,
    UUID versionId,
    UUID artifactId,
    String sha256,
    long byteLength) {}
